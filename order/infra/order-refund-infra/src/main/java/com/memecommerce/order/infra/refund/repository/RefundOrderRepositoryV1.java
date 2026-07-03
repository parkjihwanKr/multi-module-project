package com.memecommerce.order.infra.refund.repository;

import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.generateOutboxId;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isConditionalCheckFailed;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.validRefundPrefix;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.refund.mapper.RefundOrderItemMapper;
import com.memecommerce.order.infra.refund.mapper.RefundOrderRequestMapper;
import com.memecommerce.order.infra.refund.validator.RefundOrderValidator;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class RefundOrderRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String orderOutboxTable;
  private final RefundOrderValidator validator;

  public RefundOrderRepositoryV1(
      DynamoDbClient dynamoDbClient, String orderTable,
      String orderOutboxTable, RefundOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.orderOutboxTable = orderOutboxTable;
    this.validator = validator;
  }

  public Order refund(RefundSyncOrderCommand cmd, Instant now) {
    validator.validateRefund(cmd, now);

    validRefundPrefix(cmd.getIdempotencyKey());

    final String outboxId = generateOutboxId(
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), cmd.getOrderId());
    Update updateOrder = RefundOrderRequestMapper.buildRefundSyncOrderUpdate(orderTable, cmd, now);
    Put putOrderOutbox = RefundOrderRequestMapper.buildRefundSyncOutboxPut(
        orderOutboxTable, cmd, outboxId, now);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updateOrder).build(),
                  TransactWriteItem.builder().put(putOrderOutbox).build()
              )
              .build()
      );
      Map<String, AttributeValue> item = dynamoDbClient.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId()))))
          .item();
      return RefundOrderItemMapper.toOrder(item);

    } catch (TransactionCanceledException tce) {
      boolean outboxAlreadyExists = false;
      boolean orderConditionFailed = false;
      Map<String, AttributeValue> oldOrder = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        if (isConditionalCheckFailed(r0.code())) {
          orderConditionFailed = true;
          oldOrder = r0.item();
        }

        if (isConditionalCheckFailed(r1.code())) {
          outboxAlreadyExists = true;
        }
      }

      if (outboxAlreadyExists) {
        if (oldOrder == null) {
          oldOrder = dynamoDbClient.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        String status = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);

        if ((OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status))
            && !cmd.getIdempotencyKey().equals(
            getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))) {
          throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
        }

        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          return RefundOrderItemMapper.toOrder(oldOrder);
        }

        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      if (orderConditionFailed) {
        if (oldOrder == null) {
          oldOrder = dynamoDbClient.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        if (oldOrder == null || oldOrder.isEmpty()) {
          throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
        }

        String status = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);

        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          assertSameRefundIdempotencyKey(oldOrder, cmd);
          return RefundOrderItemMapper.toOrder(oldOrder);
        }

        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private static void assertSameRefundIdempotencyKey(
      Map<String, AttributeValue> oldOrder, RefundSyncOrderCommand cmd) {
    String idempotencyKey = getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);

    if (!cmd.getIdempotencyKey().equals(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }
}
