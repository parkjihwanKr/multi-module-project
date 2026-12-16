package com.memecommerce.order.infra.delivery.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class AutoConfirmCompletedOrderDdbAdapterV1Test {
  private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

  @Test
  void confirm_leavesCompletedOrderUntouchedOneMillisecondBeforeSevenDays() {
    Instant completedAt = NOW.minusSeconds(7 * 24 * 60 * 60L).plusMillis(1);
    assertNoTransition(order(OrderStatus.COMPLETED, completedAt));
  }

  @Test
  void confirm_doesNotWriteAgainForAlreadyConfirmedOrder() {
    assertNoTransition(order(OrderStatus.CONFIRMED, NOW.minusSeconds(7 * 24 * 60 * 60L)));
  }

  @Test
  void confirm_leavesOrderInReturnReviewUntouchedAfterSevenDays() {
    assertNoTransition(order(OrderStatus.COMPLETED, NOW.minusSeconds(8 * 24 * 60 * 60L))
        .toBuilder().refundReviewKey("refund-review").build());
  }

  @Test
  void confirm_leavesRefundingOrderUntouchedAfterSevenDays() {
    assertNoTransition(order(OrderStatus.REFUNDING, NOW.minusSeconds(8 * 24 * 60 * 60L)));
  }

  private static void assertNoTransition(Order before) {
    AtomicReference<TransactWriteItemsRequest> transaction = new AtomicReference<>();
    var result = new AutoConfirmCompletedOrderDdbAdapterV1(client(before, before, transaction), "orders")
        .confirm(new AutoConfirmCompletedOrderCommand("order-1"), NOW);

    assertEquals(before.getStatus().getCode(), result.status());
    assertFalse(result.transitioned());
    assertNull(transaction.get());
  }

  @Test
  void confirm_transitionsCompletedOrderAtExactlySevenDays_withHistoryAndSummary() {
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    Order completed = order(OrderStatus.COMPLETED, NOW.minusSeconds(7 * 24 * 60 * 60L));
    Order confirmed = order(OrderStatus.CONFIRMED, completed.getCompletedAt());

    var result =
        new AutoConfirmCompletedOrderDdbAdapterV1(
                client(completed, confirmed, transactionRef), "orders")
            .confirm(new AutoConfirmCompletedOrderCommand("order-1"), NOW);

    assertEquals("CONFIRMED", result.status());
    assertEquals(true, result.transitioned());
    TransactWriteItemsRequest transaction = transactionRef.get();
    assertEquals(3, transaction.transactItems().size());
    var orderUpdate = transaction.transactItems().get(0).update();
    assertEquals(
        "((#status = :completed AND #completedAt <= :cutoff AND #orderType IN (:product, :lineOrder)) OR (#status"
            + " = :paid AND #paidAt <= :cutoff AND #orderType IN (:emoji, :memeEmoji))) AND attribute_not_exists(refundReviewKey)",
        orderUpdate.conditionExpression());
    assertEquals("COMPLETED", orderUpdate.expressionAttributeValues().get(":completed").s());
    assertEquals("CONFIRMED", orderUpdate.expressionAttributeValues().get(":confirmed").s());
    assertEquals(Long.toString(completed.getCompletedAt().toEpochMilli()),
        orderUpdate.expressionAttributeValues().get(":cutoff").n());
    assertEquals(
        "ORDER_HISTORY_SUMMARY#order-1",
        transaction.transactItems().get(1).update().key().get("id").s());
    assertEquals(
        "ORDER_SUMMARY#buyer-1", transaction.transactItems().get(2).update().key().get("id").s());
    assertEquals(
        "completedCount",
        transaction.transactItems().get(2).update().expressionAttributeNames().get("#sourceCount"));
  }

  @Test
  void confirm_transitionsPaidEmojiOrderOlderThanSevenDays_withPaidSummaryTransition() {
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    Instant paidAt = NOW.minusSeconds(7 * 24 * 60 * 60L);
    Order paid = digitalOrder(OrderStatus.PAID, OrderType.EMOJI, paidAt);
    Order confirmed = digitalOrder(OrderStatus.CONFIRMED, OrderType.EMOJI, paidAt);

    var result =
        new AutoConfirmCompletedOrderDdbAdapterV1(client(paid, confirmed, transactionRef), "orders")
            .confirm(new AutoConfirmCompletedOrderCommand("order-1"), NOW);

    assertEquals("CONFIRMED", result.status());
    assertEquals(true, result.transitioned());
    var orderUpdate = transactionRef.get().transactItems().get(0).update();
    assertEquals("PAID", orderUpdate.expressionAttributeValues().get(":paid").s());
    assertEquals("EMOJI", orderUpdate.expressionAttributeValues().get(":emoji").s());
    assertEquals("MEME_EMOJI", orderUpdate.expressionAttributeValues().get(":memeEmoji").s());
    assertEquals(
        "paidCount",
        transactionRef
            .get()
            .transactItems()
            .get(2)
            .update()
            .expressionAttributeNames()
            .get("#sourceCount"));
  }

  @Test
  void confirm_transitionsPaidMemeEmojiOrderOlderThanSevenDays() {
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    Instant paidAt = NOW.minusSeconds(7 * 24 * 60 * 60L);
    Order paid = digitalOrder(OrderStatus.PAID, OrderType.MEME_EMOJI, paidAt);
    Order confirmed = digitalOrder(OrderStatus.CONFIRMED, OrderType.MEME_EMOJI, paidAt);

    var result =
        new AutoConfirmCompletedOrderDdbAdapterV1(client(paid, confirmed, transactionRef), "orders")
            .confirm(new AutoConfirmCompletedOrderCommand("order-1"), NOW);

    assertEquals("CONFIRMED", result.status());
    assertEquals(true, result.transitioned());
    assertEquals(
        "paidCount",
        transactionRef
            .get()
            .transactItems()
            .get(2)
            .update()
            .expressionAttributeNames()
            .get("#sourceCount"));
  }

  private static DynamoDbClient client(
      Order before, Order after, AtomicReference<TransactWriteItemsRequest> transactionRef) {
    AtomicInteger reads = new AtomicInteger();
    return (DynamoDbClient)
        Proxy.newProxyInstance(
            AutoConfirmCompletedOrderDdbAdapterV1Test.class.getClassLoader(),
            new Class<?>[] {DynamoDbClient.class},
            (ignored, method, args) -> {
              if ("getItem".equals(method.getName())) {
                return GetItemResponse.builder()
                    .item(OrderItemMapper.toItem(reads.getAndIncrement() == 0 ? before : after))
                    .build();
              }
              if ("transactWriteItems".equals(method.getName())) {
                transactionRef.set((TransactWriteItemsRequest) args[0]);
                return TransactWriteItemsResponse.builder().build();
              }
              if ("serviceName".equals(method.getName())) return "DynamoDb";
              throw new UnsupportedOperationException(method.getName());
            });
  }

  private static Order order(OrderStatus status, Instant completedAt) {
    return Order.builder()
        .id("order-1")
        .orderType(OrderType.PRODUCT)
        .targetId("product-1")
        .quantity(1L)
        .status(status)
        .orderedSub("buyer-1")
        .itemOwnerSub("seller-1")
        .idempotencyKey("completed-1")
        .createdAt(NOW.minusSeconds(8 * 24 * 60 * 60L))
        .updatedAt(completedAt)
        .completedAt(completedAt)
        .ver(1L)
        .build();
  }

  private static Order digitalOrder(OrderStatus status, OrderType orderType, Instant paidAt) {
    return Order.builder()
        .id("order-1")
        .orderType(orderType)
        .targetId("emoji-1")
        .quantity(1L)
        .status(status)
        .orderedSub("buyer-1")
        .itemOwnerSub("seller-1")
        .idempotencyKey("paid-1")
        .createdAt(NOW.minusSeconds(8 * 24 * 60 * 60L))
        .updatedAt(paidAt)
        .paidAt(paidAt)
        .ver(1L)
        .build();
  }
}
