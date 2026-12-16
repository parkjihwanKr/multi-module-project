package com.memecommerce.order.infra.consumer.event.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.consumer.event.mapper.OrderConsumerEventDdbRequestMapper;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.mapper.OrderOutboxEventRequestMapper;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.order.port.service.OrderLineServiceV1;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class OrderConsumerEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final OrderLineServiceV1 lineService;
  private final String orderTable;
  private final String outboxTable;

  public OrderConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String orderTable, String outboxTable) {
    this(dynamoDbClient, orderTable, outboxTable, null);
  }

  public OrderConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable,
      OrderLineServiceV1 lineService) {
    this.lineService = lineService;
    this.dynamoDbClient = OrderDdbAdapterSupport.requireDynamoDbClient(dynamoDbClient);
    this.orderTable = OrderDdbAdapterSupport.requireTable(orderTable);
    this.outboxTable = OrderDdbAdapterSupport.requireTable(outboxTable);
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
          OrderConsumerEventDdbRequestMapper.buildMarkStatusIfAwaitingPaymentTransactWriteItem(
              this.orderTable,
              orderId,
              targetStatus,
              now));
      items.add(
          OrderConsumerEventDdbRequestMapper.buildMarkStatusIfAwaitingPaymentTransactWriteItem2(
              this.orderTable,
              orderId,
              targetStatus,
              now));
      items.add(
          OrderConsumerEventDdbRequestMapper.buildMarkStatusIfAwaitingPaymentTransactWriteItem3(
              this.orderTable,
              before,
              targetStatus,
              now));
      if (targetStatus == OrderStatus.PAID) {
        items.add(
            OrderConsumerEventDdbRequestMapper.buildMarkStatusIfAwaitingPaymentTransactWriteItem4(
                this.orderTable,
                before,
                now));
      }

      dynamoDbClient.transactWriteItems(
          OrderConsumerEventDdbRequestMapper.buildMarkStatusIfAwaitingPaymentTransactWriteItems(items));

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

  public void createPaymentPendingOrder(
      ConsumeOrderOutboxMessageResult messageResult, Instant now) {
    try {
      List<TransactWriteItem> items = new ArrayList<>();
      items.add(
          OrderConsumerEventDdbRequestMapper.buildCreatePaymentPendingOrderTransactWriteItem(
              this.orderTable,
              messageResult,
              now));
      items.add(
          OrderConsumerEventDdbRequestMapper.buildCreatePaymentPendingOrderTransactWriteItem2(
              this.orderTable,
              messageResult,
              now));
      items.add(
          OrderConsumerEventDdbRequestMapper.buildCreatePaymentPendingOrderTransactWriteItem3(
              this.orderTable,
              messageResult,
              now));

      dynamoDbClient.transactWriteItems(
          OrderConsumerEventDdbRequestMapper.buildCreatePaymentPendingOrderTransactWriteItems(items));
    } catch (TransactionCanceledException | ConditionalCheckFailedException ex) {
      Order current = findCurrent(messageResult.getOrderId());
      if (current != null && current.getStatus() == OrderStatus.PAYMENT_PENDING) {
        return;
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
    updateRequired(
        () ->
            dynamoDbClient.updateItem(
                OrderOutboxEventRequestMapper.buildOutboxDoneUpdate(outboxTable, outboxId, now)));
  }

  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    updateRequired(
        () ->
            dynamoDbClient.updateItem(
                OrderOutboxEventRequestMapper.buildOutboxFailedUpdate(
                    outboxTable, outboxId, lastError, now)));
  }

  private Order findCurrent(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderConsumerEventDdbRequestMapper.buildFindCurrentGetItem(this.orderTable, id))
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

  public void markExpiryDone(String id, Instant now) {
    dynamoDbClient.updateItem(
        OrderConsumerEventDdbRequestMapper.buildMarkExpiryDoneUpdateItem(this.outboxTable, id, now));
  }

  public void expireLineOrder(String id, Instant now) {
    lineService.expire(id, now);
  }
}
