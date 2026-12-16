package com.memecommerce.product.infra.export.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class ProductStockStatusTest {
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final ProductStockStatusDdbAdapter adapter =
      new ProductStockStatusDdbAdapter(ddb, "products", "inventory", "catalog-outbox");
  private final Instant now = Instant.parse("2026-10-02T00:00:00Z");

  @Test
  void oneEmptyOptionDoesNotBlockAnotherAvailableOption() throws Exception {
    reads(
        product("ON_SALE", List.of("p#BLACK#M", "p#BLACK#L")),
        Map.of("p#BLACK#M", stock(0, 3), "p#BLACK#L", stock(4, 0)));
    adapter.synchronize("p", now);
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
    verify(ddb, never()).updateItem(any(UpdateItemRequest.class));
  }

  @Test
  void repeatedStockEventsWithUnchangedStatusDoNotWriteProductOrCatalog() {
    for (String status : List.of("ON_SALE", "TEMPORARILY_SOLD_OUT", "SOLD_OUT")) {
      long available = "ON_SALE".equals(status) ? 4 : 0;
      long reserved = "TEMPORARILY_SOLD_OUT".equals(status) ? 2 : 0;
      reads(product(status, List.of("p#BLACK#M")), Map.of("p#BLACK#M", stock(available, reserved)));
      adapter.synchronize("p", now);
      adapter.synchronize("p", now.plusSeconds(1));
    }
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
    verify(ddb, never()).updateItem(any(UpdateItemRequest.class));
  }

  @Test
  void allAvailableZeroAndSomeReservationsMakeTemporarySoldOut() throws Exception {
    verifyStatus("ON_SALE", "TEMPORARILY_SOLD_OUT", 0, 3, 0, 4);
  }

  @Test
  void noAvailableOrReservedStocksMakesFinalSoldOut() throws Exception {
    var tx = verifyStatus("TEMPORARILY_SOLD_OUT", "SOLD_OUT", 0, 0, 0, 0);
    assertTrue(
        tx.transactItems().stream()
            .anyMatch(
                x ->
                    x.update() != null
                        && x.update().expressionAttributeNames().containsValue("soldOutCount")));
  }

  @Test
  void expiryReleaseRestoresTemporarySoldOutToOnSale() throws Exception {
    verifyStatus("TEMPORARILY_SOLD_OUT", "ON_SALE", 3, 0, 0, 4);
  }

  @Test
  void refundRestockRestoresSoldOutToOnSale() throws Exception {
    verifyStatus("SOLD_OUT", "ON_SALE", 3, 0, 0, 0);
  }

  @Test
  void releaseAfterSaleEndCannotReopenSales() throws Exception {
    Map<String, AttributeValue> item = product("TEMPORARILY_SOLD_OUT", List.of("p#BLACK#M"));
    item.put("saleEndAt", AttributeValue.fromN(Long.toString(now.minusSeconds(1).toEpochMilli())));
    reads(item, Map.of("p#BLACK#M", stock(3, 0)));
    adapter.synchronize("p", now);
    assertEquals(
        "SALE_ENDED",
        transaction().transactItems().get(0).update().expressionAttributeValues().get(":next").s());
  }

  @Test
  void draftDeletedAndRejectedAreNeverOpenedByStockEvents() {
    for (String status : List.of("REVIEW_PENDING", "DELETED", "REJECTED", "COMING_SOON")) {
      reads(product(status, List.of("p#BLACK#M")), Map.of("p#BLACK#M", stock(3, 0)));
      adapter.synchronize("p", now);
    }
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  @Test
  void concurrentInventoryChangeRetriesUsingFreshQuantities() throws Exception {
    var calls = new java.util.concurrent.atomic.AtomicInteger();
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenAnswer(
            call -> {
              GetItemRequest get = call.getArgument(0);
              return GetItemResponse.builder()
                  .item(
                      "products".equals(get.tableName())
                          ? product("ON_SALE", List.of("p#BLACK#M"))
                          : stock(calls.get() == 0 ? 0 : 3, 0))
                  .build();
            });
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenAnswer(
            call -> {
              if (calls.getAndIncrement() == 0)
                throw TransactionCanceledException.builder()
                    .cancellationReasons(
                        CancellationReason.builder().code("ConditionalCheckFailed").build())
                    .build();
              return TransactWriteItemsResponse.builder().build();
            });
    adapter.synchronize("p", now);
    var tx = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb, times(1)).transactWriteItems(tx.capture());
    assertEquals(
        "SOLD_OUT",
        tx.getAllValues()
            .get(0)
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":next")
            .s());
    // 재조회 결과가 기존 ON_SALE과 같으면 추가 쓰기 없이 종료한다.
    assertEquals(4, mockingDetails(ddb).getInvocations().stream()
        .filter(call -> "getItem".equals(call.getMethod().getName())).count());
  }

  @Test
  void overHundredOptionsRemainAcceptedWithoutExceedingTransactionLimit() {
    List<String> ids =
        java.util.stream.IntStream.range(0, 120).mapToObj(i -> "p#COLOR" + i + "#M").toList();
    Map<String, Map<String, AttributeValue>> stocks = new HashMap<>();
    ids.forEach(id -> stocks.put(id, stock(1, 0)));
    reads(product("TEMPORARILY_SOLD_OUT", ids), stocks);
    adapter.synchronize("p", now);
    assertTrue(transaction().transactItems().size() <= 100);
    verify(ddb, times(121)).getItem(any(GetItemRequest.class));
  }

  private TransactWriteItemsRequest verifyStatus(
      String previous, String next, long a1, long r1, long a2, long r2) throws Exception {
    reads(
        product(previous, List.of("p#BLACK#M", "p#BLACK#L")),
        Map.of("p#BLACK#M", stock(a1, r1), "p#BLACK#L", stock(a2, r2)));
    adapter.synchronize("p", now);
    var tx = transaction();
    var update = tx.transactItems().get(0).update();
    assertEquals(next, update.expressionAttributeValues().get(":next").s());
    assertTrue(update.conditionExpression().contains("ver = :ver"));
    var event =
        tx.transactItems().stream()
            .filter(x -> x.put() != null && "catalog-outbox".equals(x.put().tableName()))
            .findFirst()
            .orElseThrow()
            .put();
    assertEquals("STOCK_STATUS_CHANGED", event.item().get("eventType").s());
    var payload = new ObjectMapper().readTree(event.item().get("payload").s());
    assertEquals(next, payload.path("status").asText());
    assertEquals(2, payload.path("productVersion").asLong());
    assertEquals(2, tx.transactItems().stream().filter(x -> x.conditionCheck() != null).count());
    return tx;
  }

  private void reads(
      Map<String, AttributeValue> product, Map<String, Map<String, AttributeValue>> stocks) {
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenAnswer(
            call -> {
              GetItemRequest get = call.getArgument(0);
              assertTrue(get.consistentRead());
              return GetItemResponse.builder()
                  .item(
                      "products".equals(get.tableName())
                          ? product
                          : stocks.get(get.key().get("id").s()))
                  .build();
            });
  }

  private Map<String, AttributeValue> product(String status, List<String> ids) {
    var item = new HashMap<String, AttributeValue>();
    item.put("id", AttributeValue.fromS("p"));
    item.put("userSub", AttributeValue.fromS("seller"));
    item.put("status", AttributeValue.fromS(status));
    item.put("ver", AttributeValue.fromN("1"));
    item.put(
        "inventoryIds", AttributeValue.fromL(ids.stream().map(AttributeValue::fromS).toList()));
    item.put(
        "saleEndAt", AttributeValue.fromN(Long.toString(now.plusSeconds(3600).toEpochMilli())));
    return item;
  }

  private static Map<String, AttributeValue> stock(long available, long reserved) {
    return Map.of(
        "availableQty",
        AttributeValue.fromN(Long.toString(available)),
        "reservedQty",
        AttributeValue.fromN(Long.toString(reserved)),
        "ver",
        AttributeValue.fromN("1"));
  }

  private TransactWriteItemsRequest transaction() {
    var request = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    return request.getValue();
  }
}
