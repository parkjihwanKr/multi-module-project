package com.memecommerce.order.infra.ddb.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.app.line.OrderLineApplicationServiceImplV1;
import com.memecommerce.order.infra.ddb.service.OrderLineServiceImplV1;
import com.memecommerce.inventory.infra.export.service.InventoryOrderTxnOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.repository.InventoryOrderTxnDdbAdapterV1;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

class OrderLineDdbAdapterV1Test {
  @Test void closedCampaignRejectsNewIntakeEvenWhenSnapshotIsStillOnSale() {
    var configured=new OrderLineDdbAdapterV1(ddb,"orders","outbox","reservations","retry");
    when(ddb.getItem(any(GetItemRequest.class))).thenAnswer(call -> {
      var request=call.getArgument(0,GetItemRequest.class);
      var item="burstProducts".equals(request.tableName()) ? java.util.Map.of(
          "campaignId",software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS("campaign-1"),
          "saleStartAt",software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromN(Long.toString(now.minusSeconds(60).toEpochMilli())),
          "saleEndAt",software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromN(Long.toString(now.plusSeconds(60).toEpochMilli())))
          : java.util.Map.of("campaignStatus",software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS("CLOSED"));
      return GetItemResponse.builder().item(item).build();
    });
    assertThrows(OrderCustomException.class,() -> configured.validateCampaign("campaign-1"));
    verify(ddb,never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final OrderLineApplicationServiceImplV1 repository =
      new OrderLineApplicationServiceImplV1(new OrderLineServiceImplV1(
          new OrderLineDdbAdapterV1(ddb, "orders", "outbox", "reservations")),
          new InventoryOrderTxnOutboundPortImplV1(new InventoryOrderTxnDdbAdapterV1(ddb, "inventory", null, null)));
  private final Instant now = Instant.parse("2026-09-24T00:00:00Z");

  @Test
  void inventoryConditionalFailureIsOutOfStock() {
    // 0: order put, 1: inventory update, 나머지: 예약과 outbox 등
    var reasons = new java.util.ArrayList<CancellationReason>();
    for (int index = 0; index < 8; index++)
      reasons.add(
          CancellationReason.builder()
              .code(index == 1 ? "ConditionalCheckFailed" : "None")
              .build());
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenThrow(TransactionCanceledException.builder().cancellationReasons(reasons).build());
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());

    OrderCustomException failure =
        assertThrows(OrderCustomException.class, () -> repository.prepare(order()));

    assertEquals(OrderExceptionCode.OUT_OF_STOCK, failure.getCode());
  }

  @Test
  void prepareTwoProductsAndEmojiInOneTransaction() {
    Order order = order();
    repository.prepare(order);
    ArgumentCaptor<TransactWriteItemsRequest> request =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    var tx = request.getValue().transactItems();
    assertEquals(8, tx.size());
    assertEquals(
        2,
        tx.stream()
            .filter(item -> item.update() != null && "inventory".equals(item.update().tableName()))
            .count());
    assertEquals(
        2,
        tx.stream()
            .filter(item -> item.put() != null && "reservations".equals(item.put().tableName()))
            .count());
    assertEquals(
        "ORDER_EXPIRE#order-1",
        tx.stream()
            .filter(item -> item.put() != null && "outbox".equals(item.put().tableName()))
            .findFirst()
            .orElseThrow()
            .put()
            .item()
            .get("id")
            .s());
  }

  @Test
  void prepareMultipleProductEmojiMemeEmojiCombinations() {
    assertPrepared(
        List.of(
            line(OrderType.PRODUCT, "product-a", 2, 1000),
            line(OrderType.PRODUCT, "product-b", 1, 1200)),
        2);
    assertPrepared(
        List.of(line(OrderType.EMOJI, "emoji-a", 1, 500), line(OrderType.EMOJI, "emoji-b", 1, 500)),
        0);
    assertPrepared(
        List.of(
            line(OrderType.MEME_EMOJI, "meme-a", 1, 500),
            line(OrderType.MEME_EMOJI, "meme-b", 1, 500)),
        0);
    assertPrepared(
        List.of(
            line(OrderType.PRODUCT, "product-a", 2, 1000),
            line(OrderType.PRODUCT, "product-b", 1, 1200),
            line(OrderType.EMOJI, "emoji-a", 1, 500),
            line(OrderType.EMOJI, "emoji-b", 1, 500),
            line(OrderType.MEME_EMOJI, "meme-a", 1, 500),
            line(OrderType.MEME_EMOJI, "meme-b", 1, 500)),
        2);
  }

  private void assertPrepared(List<OrderLine> lines, long products) {
    clearInvocations(ddb);
    Order order =
        order().toBuilder()
            .lines(lines)
            .quantity(lines.stream().mapToLong(OrderLine::getQuantity).sum())
            .totalPrice(
                lines.stream()
                    .map(OrderLine::getTotalPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add))
            .build();
    repository.prepare(order);
    ArgumentCaptor<TransactWriteItemsRequest> captor =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(captor.capture());
    var tx = captor.getValue().transactItems();
    assertEquals(4 + products * 2, tx.size());
    assertEquals(
        products,
        tx.stream()
            .filter(item -> item.update() != null && "inventory".equals(item.update().tableName()))
            .count());
    assertEquals(
        products,
        tx.stream()
            .filter(item -> item.put() != null && "reservations".equals(item.put().tableName()))
            .count());
    assertEquals(lines.size(), OrderItemMapper.toDomain(tx.get(0).put().item()).getLines().size());
    assertEquals(
        "ORDER_EXPIRE#order-1",
        tx.stream()
            .filter(item -> item.put() != null && "outbox".equals(item.put().tableName()))
            .findFirst()
            .orElseThrow()
            .put()
            .item()
            .get("id")
            .s());
  }

  @Test
  void expiryReleasesEveryProductOnlyAfterDeadline() {
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(OrderItemMapper.toItem(order())).build());
    assertThrows(
        OrderCustomException.class, () -> repository.expire("order-1", now.plusSeconds(899)));
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
    repository.expire("order-1", now.plusSeconds(900));
    ArgumentCaptor<TransactWriteItemsRequest> request =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    var tx = request.getValue().transactItems();
    assertEquals(7, tx.size());
    assertTrue(tx.get(0).update().conditionExpression().contains("#expiresAt <= :now"));
    assertEquals(
        2,
        tx.stream()
            .filter(item -> item.update() != null && "inventory".equals(item.update().tableName()))
            .count());
  }

  @Test
  void paidProductAndMemeEmojiConsumesOnlyProductReservation() {
    assertPaid(
        List.of(
            line(OrderType.PRODUCT, "product-a", 2, 1000),
            line(OrderType.MEME_EMOJI, "meme-a", 1, 500)),
        1);
  }

  @Test
  void paidMemeEmojiAndEmojiDoesNotTouchInventoryOrReservations() {
    assertPaid(
        List.of(
            line(OrderType.MEME_EMOJI, "meme-a", 1, 500), line(OrderType.EMOJI, "emoji-a", 1, 500)),
        0);
  }

  private void assertPaid(List<OrderLine> lines, long products) {
    Order pending =
        order().toBuilder()
            .status(OrderStatus.PAYMENT_CONFIRMING)
            .lines(lines)
            .quantity(lines.stream().mapToLong(OrderLine::getQuantity).sum())
            .totalPrice(
                lines.stream()
                    .map(OrderLine::getTotalPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add))
            .build();
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(OrderItemMapper.toItem(pending)).build());

    repository.paid("order-1", "confirm-key-1", now.plusSeconds(10));

    ArgumentCaptor<TransactWriteItemsRequest> captor =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(captor.capture());
    var tx = captor.getValue().transactItems();
    assertEquals(3 + products * 2, tx.size());
    assertEquals(
        products,
        tx.stream()
            .filter(item -> item.update() != null && "inventory".equals(item.update().tableName()))
            .count());
    assertEquals(
        products,
        tx.stream()
            .filter(
                item -> item.update() != null && "reservations".equals(item.update().tableName()))
            .count());
    assertTrue(tx.get(0).update().conditionExpression().contains("confirmKey = :key"));
  }

  @Test
  void differentOptionsOfSameProductRemainIndependentThroughPrepareAndExpiry() {
    List<OrderLine> lines = List.of(variant("M", 3), variant("L", 4));
    Order order =
        order().toBuilder().lines(lines).quantity(7L).totalPrice(BigDecimal.valueOf(7000)).build();
    repository.prepare(order);
    ArgumentCaptor<TransactWriteItemsRequest> captor =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(captor.capture());
    var tx = captor.getValue().transactItems();
    assertEquals(
        List.of("product-a#BLACK#M", "product-a#BLACK#L"),
        tx.stream()
            .filter(x -> x.update() != null && "inventory".equals(x.update().tableName()))
            .map(x -> x.update().key().get("id").s())
            .toList());
    var restored = OrderItemMapper.toDomain(tx.get(0).put().item());
    assertEquals(
        List.of("M", "L"), restored.getLines().stream().map(OrderLine::getTargetItemSize).toList());
    assertEquals(
        2,
        tx.stream()
            .filter(x -> x.put() != null && "reservations".equals(x.put().tableName()))
            .map(x -> x.put().item().get("orderId").s())
            .distinct()
            .count());
    clearInvocations(ddb);
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(OrderItemMapper.toItem(order)).build());
    repository.expire("order-1", now.plusSeconds(900));
    verify(ddb).transactWriteItems(captor.capture());
    assertEquals(
        List.of("product-a#BLACK#M", "product-a#BLACK#L"),
        captor.getValue().transactItems().stream()
            .filter(x -> x.update() != null && "inventory".equals(x.update().tableName()))
            .map(x -> x.update().key().get("id").s())
            .toList());
  }

  @Test
  void paymentConsumesSelectedOptionsAndRetryIdentityIncludesOptions() {
    assertPaid(List.of(variant("M", 3), variant("L", 4)), 2);
    assertFalse(
        OrderLineDdbAdapterV1.sameOrder(
            order().toBuilder().lines(List.of(variant("M", 3))).build(),
            order().toBuilder().lines(List.of(variant("L", 3))).build()));
  }

  @Test
  void manualCancellationReleasesOnlySelectedOptionsAndReservations() {
    Order pending = order().toBuilder().lines(List.of(variant("M", 3), variant("L", 4))).build();
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(OrderItemMapper.toItem(pending)).build());
    repository.cancel("order-1", now.plusSeconds(10));
    var request = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    var tx = request.getValue().transactItems();
    assertEquals(
        List.of("product-a#BLACK#M", "product-a#BLACK#L"),
        tx.stream()
            .filter(x -> x.update() != null && "inventory".equals(x.update().tableName()))
            .map(x -> x.update().key().get("id").s())
            .toList());
    assertEquals(
        2,
        tx.stream()
            .filter(
                x ->
                    x.update() != null
                        && "reservations".equals(x.update().tableName())
                        && "RELEASED"
                            .equals(x.update().expressionAttributeValues().get(":next").s()))
            .count());
  }

  @Test
  void confirmedRefundRestocksSelectedOptionsAndMarksReservationsRefundedOnce() {
    Order refunding =
        order().toBuilder()
            .status(OrderStatus.REFUNDING)
            .idempotencyKey("refund-key")
            .lines(List.of(variant("M", 3), variant("L", 4)))
            .build();
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(GetItemResponse.builder().item(OrderItemMapper.toItem(refunding)).build());
    repository.refunded("order-1", "refund-key", now);
    var request = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    var stocks =
        request.getValue().transactItems().stream()
            .filter(x -> x.update() != null && "inventory".equals(x.update().tableName()))
            .map(x -> x.update())
            .toList();
    assertEquals(
        List.of("product-a#BLACK#M", "product-a#BLACK#L"),
        stocks.stream().map(x -> x.key().get("id").s()).toList());
    assertEquals(
        List.of("3", "4"),
        stocks.stream().map(x -> x.expressionAttributeValues().get(":qty").n()).toList());
    assertTrue(
        stocks.stream().allMatch(x -> x.updateExpression().contains("totalQty = totalQty + :qty")));
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenReturn(
            GetItemResponse.builder()
                .item(
                    OrderItemMapper.toItem(
                        refunding.toBuilder().status(OrderStatus.REFUNDED).build()))
                .build());
    clearInvocations(ddb);
    repository.refunded("order-1", "refund-key", now.plusSeconds(10));
    verify(ddb, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
  }

  private static OrderLine variant(String size, long quantity) {
    return OrderLine.builder()
        .targetType(OrderType.PRODUCT)
        .targetId("product-a")
        .targetItemColor("BLACK")
        .targetItemSize(size)
        .quantity(quantity)
        .unitPrice(BigDecimal.valueOf(1000))
        .totalPrice(BigDecimal.valueOf(1000 * quantity))
        .reservationId("order-1#product-a#BLACK#" + size)
        .build();
  }

  private Order order() {
    return Order.builder()
        .id("order-1")
        .orderedSub("buyer")
        .idempotencyKey("idem-1")
        .status(OrderStatus.PAYMENT_PENDING)
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .totalPrice(BigDecimal.valueOf(3700))
        .quantity(4L)
        .lines(
            List.of(
                line(OrderType.PRODUCT, "product-a", 2, 1000),
                line(OrderType.PRODUCT, "product-b", 1, 1200),
                line(OrderType.EMOJI, "emoji-a", 1, 500)))
        .build();
  }

  private static OrderLine line(OrderType type, String id, long quantity, long unitPrice) {
    return OrderLine.builder()
        .targetType(type)
        .targetId(id)
        .quantity(quantity)
        .unitPrice(BigDecimal.valueOf(unitPrice))
        .totalPrice(BigDecimal.valueOf(unitPrice * quantity))
        .reservationId(type == OrderType.PRODUCT ? "order-1#" + id : null)
        .build();
  }
}
