package com.memecommerce.order.infra.fulfillment.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.fulfillment.validator.RequestProductFulfillmentOrderValidator;
import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class RequestProductFulfillmentOrderDdbAdapterV1Test {
  private static final Instant REQUESTED_AT = Instant.parse("2026-09-22T00:00:00Z");

  @Test
  void request_transactsPaidToFulfillmentRequestedAndCreatesOutbox() {
    Order paid = order(OrderStatus.PAID, "payment-1");
    Order requested = order(OrderStatus.FULFILLMENT_REQUESTED, "fulfillment-request-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    AtomicInteger reads = new AtomicInteger();
    DynamoDbClient client = client(paid, requested, reads, transactionRef);

    Order result = adapter(client).request(command(), REQUESTED_AT);

    assertEquals(OrderStatus.FULFILLMENT_REQUESTED, result.getStatus());
    TransactWriteItemsRequest transaction = transactionRef.get();
    assertEquals(2, transaction.transactItems().size());
    assertEquals("orders", transaction.transactItems().get(0).update().tableName());
    assertEquals(
        "PAID",
        transaction.transactItems().get(0).update().expressionAttributeValues().get(":paid").s());
    assertEquals(
        "FULFILLMENT_REQUESTED",
        transaction
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":requested")
            .s());
    assertEquals(
        "seller-1",
        transaction
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":itemOwnerSub")
            .s());
    assertEquals("order-outbox", transaction.transactItems().get(1).put().tableName());
    assertEquals(
        "ORDER_FULFILLMENT_REQUESTED#order-1",
        transaction.transactItems().get(1).put().item().get("id").s());
    assertEquals("PENDING", transaction.transactItems().get(1).put().item().get("status").s());
  }

  @Test
  void request_sameIdempotencyAfterAlreadyRequested_returnsOrderWithoutNewTransaction() {
    Order requested = order(OrderStatus.FULFILLMENT_REQUESTED, "fulfillment-request-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    AtomicInteger reads = new AtomicInteger();

    Order result =
        adapter(client(requested, requested, reads, transactionRef))
            .request(command(), REQUESTED_AT);

    assertEquals(OrderStatus.FULFILLMENT_REQUESTED, result.getStatus());
    assertEquals(null, transactionRef.get());
    assertEquals(1, reads.get());
  }

  @Test
  void request_blankOrderId_isRejectedByValidator() {
    RequestProductFulfillmentOrderDdbAdapterV1 adapter =
        adapter(
            client(
                order(OrderStatus.PAID, "payment-1"),
                order(OrderStatus.PAID, "payment-1"),
                new AtomicInteger(),
                new AtomicReference<>()));

    assertThrows(
        IllegalArgumentException.class,
        () -> new RequestProductFulfillmentCommand(" ", "seller-1", "fulfillment-request-1"));
  }

  @Test
  void ship_transactsRequestedToShippingAndCreatesShippedOutbox() {
    Order requested = order(OrderStatus.FULFILLMENT_REQUESTED, "fulfillment-request-1");
    Order shipping = order(OrderStatus.SHIPPING, "ship-request-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();
    Order result =
        adapter(client(requested, shipping, new AtomicInteger(), transactionRef))
            .ship(shipCommand(), REQUESTED_AT);

    assertEquals(OrderStatus.SHIPPING, result.getStatus());
    TransactWriteItemsRequest transaction = transactionRef.get();
    assertEquals(2, transaction.transactItems().size());
    assertEquals(
        "FULFILLMENT_REQUESTED",
        transaction
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":requested")
            .s());
    assertEquals(
        "SHIPPING",
        transaction
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":shipping")
            .s());
    assertEquals(
        "seller-1",
        transaction
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":itemOwnerSub")
            .s());
    assertEquals(
        "ORDER_SHIPPED#order-1", transaction.transactItems().get(1).put().item().get("id").s());
    assertEquals("ORDER_SHIPPED", transaction.transactItems().get(1).put().item().get("type").s());
  }

  @Test
  void ship_sameIdempotencyAfterShipping_doesNotCreateSecondOutbox() {
    Order shipping = order(OrderStatus.SHIPPING, "ship-request-1");
    AtomicReference<TransactWriteItemsRequest> transactionRef = new AtomicReference<>();

    Order result =
        adapter(client(shipping, shipping, new AtomicInteger(), transactionRef))
            .ship(shipCommand(), REQUESTED_AT);

    assertEquals(OrderStatus.SHIPPING, result.getStatus());
    assertEquals(null, transactionRef.get());
  }

  private static RequestProductFulfillmentOrderDdbAdapterV1 adapter(DynamoDbClient client) {
    return new RequestProductFulfillmentOrderDdbAdapterV1(
        client, "orders", "order-outbox", new RequestProductFulfillmentOrderValidator());
  }

  private static DynamoDbClient client(
      Order before,
      Order after,
      AtomicInteger reads,
      AtomicReference<TransactWriteItemsRequest> transactionRef) {
    return (DynamoDbClient)
        Proxy.newProxyInstance(
            RequestProductFulfillmentOrderDdbAdapterV1Test.class.getClassLoader(),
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
              if ("serviceName".equals(method.getName())) {
                return "DynamoDb";
              }
              throw new UnsupportedOperationException(method.getName());
            });
  }

  private static RequestProductFulfillmentCommand command() {
    return new RequestProductFulfillmentCommand("order-1", "seller-1", "fulfillment-request-1");
  }

  private static ShipProductOrderCommand shipCommand() {
    return ShipProductOrderCommand.of("order-1", "seller-1", "ship-request-1");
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
        .createdAt(REQUESTED_AT)
        .updatedAt(REQUESTED_AT)
        .ver(1L)
        .build();
  }
}
