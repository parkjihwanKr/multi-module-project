package com.memecommerce.order.infra.delivery.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.delivery.validator.ConfirmProductOrderReceiptValidator;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class ConfirmProductOrderReceiptDdbAdapterV1Test {
  private static final Instant CONFIRMED_AT = Instant.parse("2026-09-23T00:00:00Z");

  @Test
  void confirm_updatesOnlyCompletedProductOwnedByBuyer() {
    Order completed = order(OrderStatus.COMPLETED, "delivery-completed-1");
    Order confirmed = order(OrderStatus.CONFIRMED, "receipt-confirm-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();

    var result =
        adapter(client(completed, confirmed, new AtomicInteger(), transactionRef))
            .confirm(command(), CONFIRMED_AT);

    assertEquals("CONFIRMED", result.status());
    TransactWriteItemsRequest transaction = transactionRef.get();
    assertEquals(1, transaction.transactItems().size());
    var update = transaction.transactItems().get(0).update();
    assertEquals("orders", update.tableName());
    assertEquals("COMPLETED", update.expressionAttributeValues().get(":completed").s());
    assertEquals("CONFIRMED", update.expressionAttributeValues().get(":confirmed").s());
    assertEquals("buyer-1", update.expressionAttributeValues().get(":orderedSub").s());
    assertEquals("PRODUCT", update.expressionAttributeValues().get(":product").s());
    assertEquals("receipt-confirm-1", update.expressionAttributeValues().get(":idem").s());
  }

  @Test
  void confirm_updatesPaidEmojiOrderOwnedByBuyer() {
    Order paidEmoji = order(OrderStatus.PAID, OrderType.EMOJI, "payment-confirmed-1");
    Order confirmed = order(OrderStatus.CONFIRMED, OrderType.EMOJI, "receipt-confirm-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();

    var result =
        adapter(client(paidEmoji, confirmed, new AtomicInteger(), transactionRef))
            .confirm(command(), CONFIRMED_AT);

    assertEquals("CONFIRMED", result.status());
    var update = transactionRef.get().transactItems().get(0).update();
    assertEquals("PAID", update.expressionAttributeValues().get(":paid").s());
    assertEquals("EMOJI", update.expressionAttributeValues().get(":emoji").s());
    assertEquals("MEME_EMOJI", update.expressionAttributeValues().get(":memeEmoji").s());
  }

  @Test
  void confirm_sameIdempotencyForConfirmedOrder_doesNotWriteAgain() {
    Order confirmed = order(OrderStatus.CONFIRMED, "receipt-confirm-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    AtomicInteger reads = new AtomicInteger();

    var result =
        adapter(client(confirmed, confirmed, reads, transactionRef))
            .confirm(command(), CONFIRMED_AT);

    assertEquals("CONFIRMED", result.status());
    assertEquals(1, reads.get());
    assertEquals(null, transactionRef.get());
  }

  private static ConfirmProductOrderReceiptDdbAdapterV1 adapter(DynamoDbClient client) {
    return new ConfirmProductOrderReceiptDdbAdapterV1(
        client, "orders", new ConfirmProductOrderReceiptValidator());
  }

  private static ConfirmProductOrderReceiptCommand command() {
    return new ConfirmProductOrderReceiptCommand("order-1", "buyer-1", "receipt-confirm-1");
  }

  private static DynamoDbClient client(
      Order before,
      Order after,
      AtomicInteger reads,
      AtomicReference<TransactWriteItemsRequest> transactionRef) {
    return (DynamoDbClient)
        Proxy.newProxyInstance(
            ConfirmProductOrderReceiptDdbAdapterV1Test.class.getClassLoader(),
            new Class<?>[] {DynamoDbClient.class},
            (ignored, method, args) -> {
              if ("getItem".equals(method.getName())) {
                Order order = reads.getAndIncrement() == 0 ? before : after;
                return GetItemResponse.builder().item(OrderItemMapper.toItem(order)).build();
              }
              if ("transactWriteItems".equals(method.getName())) {
                transactionRef.set((TransactWriteItemsRequest) args[0]);
                return TransactWriteItemsResponse.builder().build();
              }
              if ("serviceName".equals(method.getName())) return "DynamoDb";
              throw new UnsupportedOperationException(method.getName());
            });
  }

  private static Order order(OrderStatus status, String idempotencyKey) {
    return order(status, OrderType.PRODUCT, idempotencyKey);
  }

  private static Order order(OrderStatus status, OrderType orderType, String idempotencyKey) {
    return Order.builder()
        .id("order-1")
        .orderType(orderType)
        .targetId("product-1")
        .quantity(1L)
        .status(status)
        .orderedSub("buyer-1")
        .itemOwnerSub("seller-1")
        .idempotencyKey(idempotencyKey)
        .createdAt(CONFIRMED_AT)
        .updatedAt(CONFIRMED_AT)
        .ver(1L)
        .build();
  }
}
