package com.memecommerce.order.infra.delivery.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.delivery.validator.CompleteProductOrderValidator;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

class CompleteProductOrderDdbAdapterV1Test {
  private static final Instant COMPLETED_AT = Instant.parse("2026-09-23T00:00:00Z");

  @Test
  void complete_updatesOnlyShippingProductOrder() {
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    var result =
        adapter(
                client(
                    order(OrderStatus.SHIPPING, "ship-1"),
                    order(OrderStatus.COMPLETED, "delivery-completed-1"),
                    new AtomicInteger(),
                    transactionRef))
            .complete(command(), COMPLETED_AT);

    assertEquals("COMPLETED", result.status());
    TransactWriteItemsRequest transaction = transactionRef.get();
    assertEquals(2, transaction.transactItems().size());
    var update = transaction.transactItems().get(0).update();
    assertEquals("orders", update.tableName());
    assertEquals("SHIPPING", update.expressionAttributeValues().get(":shipping").s());
    assertEquals("COMPLETED", update.expressionAttributeValues().get(":completed").s());
    assertEquals("PRODUCT", update.expressionAttributeValues().get(":product").s());
    assertEquals("delivery-completed-1", update.expressionAttributeValues().get(":idem").s());
    assertEquals("ORDER", update.expressionAttributeValues().get(":lineOrder").s());
    assertEquals("#status = :shipping AND #orderType IN (:product, :lineOrder)", update.conditionExpression());
    assertEquals(
        "ORDER_COMPLETED#order-1", transaction.transactItems().get(1).put().item().get("id").s());
    assertEquals(
        "ORDER_COMPLETED", transaction.transactItems().get(1).put().item().get("type").s());
  }

  @Test
  void complete_sameIdempotencyForCompletedOrder_doesNotWriteAgain() {
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    AtomicInteger reads = new AtomicInteger();
    Order completed = order(OrderStatus.COMPLETED, "delivery-completed-1");

    var result =
        adapter(client(completed, completed, reads, transactionRef))
            .complete(command(), COMPLETED_AT);

    assertEquals("COMPLETED", result.status());
    assertEquals(1, reads.get());
    assertNull(transactionRef.get());
  }

  @Test
  void complete_rejectsOrderThatIsNotShipping_withoutCreatingOutbox() {
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    Order paid = order(OrderStatus.PAID, "payment-confirmed-1");

    assertThrows(
        OrderCustomException.class,
        () -> adapter(conflictClient(paid, transactionRef)).complete(command(), COMPLETED_AT));

    TransactWriteItemsRequest transaction = transactionRef.get();
    assertEquals(2, transaction.transactItems().size());
    assertEquals(
        "SHIPPING",
        transaction
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":shipping")
            .s());
    assertEquals("orders-outbox", transaction.transactItems().get(1).put().tableName());
  }

  private static CompleteProductOrderDdbAdapterV1 adapter(DynamoDbClient client) {
    return new CompleteProductOrderDdbAdapterV1(
        client, "orders", "orders-outbox", new CompleteProductOrderValidator());
  }

  private static CompleteProductOrderCommand command() {
    return CompleteProductOrderCommand.of(
        "order-1", "delivery-completed-1", "04", "123456789012", "sweet-evt-0001", COMPLETED_AT);
  }

  private static DynamoDbClient client(
      Order before,
      Order after,
      AtomicInteger reads,
      AtomicReference<TransactWriteItemsRequest> transactionRef) {
    return (DynamoDbClient)
        Proxy.newProxyInstance(
            CompleteProductOrderDdbAdapterV1Test.class.getClassLoader(),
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

  private static DynamoDbClient conflictClient(
      Order current, AtomicReference<TransactWriteItemsRequest> transactionRef) {
    return (DynamoDbClient)
        Proxy.newProxyInstance(
            CompleteProductOrderDdbAdapterV1Test.class.getClassLoader(),
            new Class<?>[] {DynamoDbClient.class},
            (ignored, method, args) -> {
              if ("getItem".equals(method.getName())) {
                return GetItemResponse.builder().item(OrderItemMapper.toItem(current)).build();
              }
              if ("transactWriteItems".equals(method.getName())) {
                transactionRef.set((TransactWriteItemsRequest) args[0]);
                throw TransactionCanceledException.builder().message("condition failed").build();
              }
              if ("serviceName".equals(method.getName())) return "DynamoDb";
              throw new UnsupportedOperationException(method.getName());
            });
  }

  private static Order order(OrderStatus status, String idempotencyKey) {
    return Order.builder()
        .id("order-1")
        .orderType(OrderType.PRODUCT)
        .targetId("product-1")
        .quantity(1L)
        .status(status)
        .orderedSub("buyer-1")
        .itemOwnerSub("seller-1")
        .idempotencyKey(idempotencyKey)
        .createdAt(COMPLETED_AT)
        .updatedAt(COMPLETED_AT)
        .ver(1L)
        .build();
  }
}
