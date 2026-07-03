package com.memecommerce.order.infra.consumer.event.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.consumer.event.mapper.OrderConsumerTxnRequestMapper;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.mapper.OrderOutboxEventRequestMapper;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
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

public class OrderConsumerEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String outboxTable;

  public OrderConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.orderTable = OrderRepositorySupport.requireTable(orderTable);
    this.outboxTable = OrderRepositorySupport.requireTable(outboxTable);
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
                  OrderConsumerTxnRequestMapper.buildMarkStatusIfAwaitingPaymentUpdate(
                      orderTable, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderConsumerTxnRequestMapper.buildMarkOrderHistorySummaryStatusUpdate(
                      orderTable, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderConsumerTxnRequestMapper.buildOrderSummaryStatusTransitionUpdate(
                      orderTable, before.getOrderedSub(), before.getStatus(), targetStatus, now))
              .build());
      if (targetStatus == OrderStatus.PAID) {
        items.add(
            TransactWriteItem.builder()
                .update(
                    OrderConsumerTxnRequestMapper.buildProductDailyPaidSummaryUpdate(
                        orderTable, before.getTargetId(), now, now))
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

  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      dynamoDbClient.updateItem(
          OrderOutboxEventRequestMapper.buildTryOutboxProcessingUpdate(outboxTable, outboxId, now));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markOutboxDone(String outboxId, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxDoneUpdate(outboxTable, outboxId, now)));
  }

  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxFailedUpdate(
            outboxTable, outboxId, lastError, now)));
  }

  private Order findCurrent(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(orderTable)
                    .key(OrderRepositorySupport.pk(id))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return null;
    return OrderItemMapper.toDomain(item);
  }

  private static void updateRequired(Runnable update) {
    try {
      update.run();
    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
