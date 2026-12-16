package com.memecommerce.promotion.infra.register.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.memecommerce.promotion.domain.entity.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class TimeSalePreparationDdbAdapterV1Test {
  private final DynamoDbClient ddb=mock(DynamoDbClient.class);
  private final Clock clock=Clock.fixed(Instant.parse("2026-10-19T07:10:00Z"),ZoneOffset.UTC);
  private final TimeSalePreparationDdbAdapterV1 adapter=new TimeSalePreparationDdbAdapterV1(ddb,
      "promotions","products","catalog","inventory","burstProducts","burstCatalog","burstInventory","analysis","retry",clock);

  private Promotion promotion() {
    return Promotion.builder().id("campaign-1").targetType(PromotionTargetType.PRODUCT).targetId("product-1")
        .userSub("seller").type(PromotionType.TIME_SALE).status(PromotionStatus.COMING_SOON)
        .startAt(Instant.parse("2026-10-19T07:30:00Z")).endAt(Instant.parse("2026-10-19T08:15:00Z"))
        .timeSaleDetails(new TimeSaleDetails(List.of(new TimeSaleStockAllocation(null,null,20)),"12900")).build();
  }
  private void originals() {
    when(ddb.getItem(any(GetItemRequest.class))).thenAnswer(call -> {
      var request=call.getArgument(0,GetItemRequest.class);
      var item=switch(request.tableName()) {
        case "products" -> Map.of("id",AttributeValue.fromS("product-1"),"userSub",AttributeValue.fromS("seller"),
            "price",AttributeValue.fromN("15000"));
        case "catalog" -> Map.of("id",AttributeValue.fromS("PRODUCT#product-1"));
        default -> Map.<String,AttributeValue>of();
      };
      return GetItemResponse.builder().item(item).build();
    });
  }
  @Test void allocationAndSnapshotsAreOneAtomicWriteWithoutChangingSourceProduct() {
    originals();adapter.prepare(promotion());
    var capture=ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(capture.capture());
    var items=capture.getValue().transactItems();
    assertEquals(7,items.size());
    assertTrue(items.stream().anyMatch(x -> x.update()!=null && "inventory".equals(x.update().tableName())
        && x.update().conditionExpression().contains("availableQty >= :qty")));
    assertTrue(items.stream().anyMatch(x -> x.put()!=null && "burstInventory".equals(x.put().tableName())
        && "20".equals(x.put().item().get("availableQty").n())));
    assertFalse(items.stream().anyMatch(x -> x.update()!=null && "products".equals(x.update().tableName())));
    assertTrue(items.stream().anyMatch(x -> x.put()!=null && "burstProducts".equals(x.put().tableName())
        && "12900".equals(x.put().item().get("price").n())));
    assertTrue(items.stream().anyMatch(x -> x.conditionCheck()!=null && "products".equals(x.conditionCheck().tableName())
        && "15000".equals(x.conditionCheck().expressionAttributeValues().get(":price").n())));
    verify(ddb,never()).putItem(any(PutItemRequest.class));
  }
  @Test void insufficientStockCannotWriteSnapshotsSeparately() {
    originals();when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(TransactionCanceledException.builder().message("conditional stock failure").build());
    assertThrows(TransactionCanceledException.class,() -> adapter.prepare(promotion()));
    verify(ddb,never()).putItem(any(PutItemRequest.class));
    verify(ddb,never()).updateItem(any(UpdateItemRequest.class));
  }
  @Test void committedPreparationIsNotAllocatedAgain() {
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(Map.of("promotionId",AttributeValue.fromS("campaign-1"))).build());
    adapter.prepare(promotion());
    verify(ddb,never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }
  @Test void unsoldStockAndReturnCountAreCommittedTogetherAfterSaleEnd() {
    var row=new HashMap<>(com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper.toItem(promotion()));
    row.remove("id");row.put("promotionId",AttributeValue.fromS("campaign-1"));
    when(ddb.query(any(QueryRequest.class))).thenAnswer(call -> {
      var request=call.getArgument(0,QueryRequest.class);
      return QueryResponse.builder().items("PREPARED".equals(request.expressionAttributeValues().get(":st").s()) ? List.of(row) : List.of()).build();
    });
    when(ddb.getItem(any(GetItemRequest.class))).thenAnswer(call -> {
      var table=call.getArgument(0,GetItemRequest.class).tableName();
      var item="burstInventory".equals(table) ? Map.of("campaignId",AttributeValue.fromS("campaign-1"),
          "availableQty",AttributeValue.fromN("20"),"reservedQty",AttributeValue.fromN("0"))
          : Map.<String,AttributeValue>of();
      return GetItemResponse.builder().item(item).build();
    });
    adapter.settleDue(promotion().getEndAt().plusSeconds(1));
    var capture=ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(capture.capture());
    var updates=capture.getValue().transactItems();
    assertEquals(3,updates.size());
    assertEquals("burstInventory",updates.get(0).update().tableName());
    assertEquals("inventory",updates.get(1).update().tableName());
    assertEquals("ADD returnedQuantity :qty",updates.get(2).update().updateExpression());
    assertEquals("20",updates.get(1).update().expressionAttributeValues().get(":qty").n());
  }
}
