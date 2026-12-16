package com.memecommerce.order.infra.event.export.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.event.export.validator.OrderOutboundValidator;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class OrderOutboundDdbAdapterV1Test {

  @Test
  void completeRefund_updatesOrderHistoryAndSummaryInOneTransaction() {
    Order refunding =
        Order.builder()
            .id("order-1")
            .targetId("product-1")
            .orderedSub("user-1")
            .status(OrderStatus.REFUNDING)
            .idempotencyKey("REFUNDING#refund-1")
            .quantity(1L)
            .price(BigDecimal.valueOf(10_000))
            .totalPrice(BigDecimal.valueOf(10_000))
            .createdAt(Instant.parse("2026-09-01T00:00:00Z"))
            .updatedAt(Instant.parse("2026-09-01T00:00:00Z"))
            .ver(2L)
            .build();
    Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item =
        OrderItemMapper.toItem(refunding);
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    DynamoDbClient client =
        (DynamoDbClient)
            Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {DynamoDbClient.class},
                (proxy, method, args) -> {
                  if ("getItem".equals(method.getName()))
                    return GetItemResponse.builder().item(item).build();
                  if ("transactWriteItems".equals(method.getName())) {
                    captured.set((TransactWriteItemsRequest) args[0]);
                    return TransactWriteItemsResponse.builder().build();
                  }
                  if ("serviceName".equals(method.getName())) return "DynamoDb";
                  throw new UnsupportedOperationException(method.getName());
                });

    new OrderOutboundDdbAdapterV1(client, "orders", "order-outbox", new OrderOutboundValidator())
        .completeRefund(
            CompleteRefundOrderCommand.of("order-1", "REFUNDING#refund-1"),
            Instant.parse("2026-09-02T00:00:00Z"));

    assertEquals(3, captured.get().transactItems().size());
    assertEquals("orders", captured.get().transactItems().get(0).update().tableName());
    assertEquals(
        "REFUNDING",
        captured
            .get()
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":refunding")
            .s());
    assertEquals(
        "REFUNDED",
        captured
            .get()
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(":refunded")
            .s());
    assertEquals(
        "ORDER_HISTORY_SUMMARY#order-1",
        captured.get().transactItems().get(1).update().key().get("id").s());
    assertEquals(
        "ORDER_SUMMARY#user-1", captured.get().transactItems().get(2).update().key().get("id").s());
  }
}
