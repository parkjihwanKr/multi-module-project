package com.memecommerce.order.infra.event.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.event.mapper.OrderRequestMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class OrderDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public OrderDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = OrderRepositorySupport.requireTable(table);
  }

  public Order markStatusIfAwaitingPayment(String orderId, String nextStatus) {

    OrderStatus targetStatus =
        OrderStatus.findByCodeOrName(nextStatus)
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.INVALID_STATUS));
    Instant now = Instant.now();

    try {
      Order before = findCurrent(orderId);
      if (before == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      List<TransactWriteItem> items = new ArrayList<>();
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderRequestMapper.buildMarkStatusIfAwaitingPaymentUpdate(
                      table, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderRequestMapper.buildMarkOrderHistorySummaryStatusUpdate(
                      table, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderRequestMapper.buildOrderSummaryStatusTransitionUpdate(
                      table, before.getOrderedSub(), before.getStatus(), targetStatus, now))
              .build());
      if (targetStatus == OrderStatus.PAID) {
        items.add(
            TransactWriteItem.builder()
                .update(
                    OrderRequestMapper.buildProductDailyPaidSummaryUpdate(
                        table, before.getTargetId(), now, now))
                .build());
      }

      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder().transactItems(items).build());

      Order current = findCurrent(orderId);
      if (current == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }
      return current;

    } catch (TransactionCanceledException | ConditionalCheckFailedException ex) {
      Order current = findCurrent(orderId);
      if (current != null && current.getStatus() == targetStatus) {
        return current;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Order findCurrent(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(OrderRepositorySupport.pk(id))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return null;
    return OrderItemMapper.toDomain(item);
  }
}
