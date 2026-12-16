package com.memecommerce.order.infra.refund.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.refund.mapper.RefundOrderItemMapper;
import com.memecommerce.order.infra.refund.mapper.RefundOrderTxnDdbRequestMapper;
import com.memecommerce.order.infra.refund.validator.RefundOrderValidator;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1.ReturnRefundReview;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.generateOutboxId;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isConditionalCheckFailed;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.validRefundPrefix;

public class RefundOrderTxnDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String orderOutboxTable;
  private final RefundOrderValidator validator;

  public RefundOrderTxnDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String orderOutboxTable,
      RefundOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.orderOutboxTable = orderOutboxTable;
    this.validator = validator;
  }

  public void requestReturnReview(RefundSyncOrderCommand command, Instant now) {
    try {
      dynamoDbClient.updateItem(request -> request.tableName(orderTable)
          .key(Map.of("id", s(command.getOrderId())))
          .updateExpression("SET refundReviewReason = :reason, refundReviewKey = :key, refundRequestedAt = :at")
          .conditionExpression("orderedSub = :buyer AND orderType IN (:product, :lineOrder) AND #status IN (:shipping, :completed)"
              + " AND attribute_not_exists(refundReviewKey)")
          .expressionAttributeNames(Map.of("#status", "status"))
          .expressionAttributeValues(Map.of(
              ":reason", s(command.getReasonCode()), ":key", s(command.getIdempotencyKey()),
              ":at", AttributeValue.fromN(Long.toString(now.toEpochMilli())), ":buyer", s(command.getSub()),
              ":product", s("PRODUCT"), ":lineOrder", s("ORDER"), ":shipping", s("SHIPPING"), ":completed", s("COMPLETED"))));
    } catch (ConditionalCheckFailedException exception) {
      var current = getOrder(command.getOrderId());
      if (current == null || !command.getIdempotencyKey().equals(current.getRefundReviewKey()))
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public ReturnRefundReview getReturnReview(String orderId) {
    var item = dynamoDbClient.getItem(request -> request.tableName(orderTable)
        .key(Map.of("id", s(orderId))).consistentRead(true)).item();
    String reason = getS(item, "refundReviewReason");
    String key = getS(item, "refundReviewKey");
    if (reason == null || key == null || reason.isBlank() || key.isBlank())
      throw OrderCustomException.invalidArgument("접수된 배송 후 환불 요청이 없습니다.");
    return new ReturnRefundReview(reason, key);
  }

  public Order refund(RefundSyncOrderCommand cmd, Instant now) {
    validator.validateRefund(cmd, now);

    validRefundPrefix(cmd.getIdempotencyKey());

    final String outboxId =
        generateOutboxId(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), cmd.getOrderId());
    Order before = getOrder(cmd.getOrderId());
    if (before == null) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    if (before.getStatus() == OrderStatus.REFUNDING || before.getStatus() == OrderStatus.REFUNDED) {
      assertSameRefundIdempotencyKey(
          Map.of(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, s(before.getIdempotencyKey())), cmd);
      return before;
    }
    Update updateOrder = RefundOrderTxnDdbRequestMapper.buildRefundSyncOrderUpdate(orderTable, cmd, now);
    Update updateHistory =
        RefundOrderTxnDdbRequestMapper.buildRefundHistoryUpdate(orderTable, cmd.getOrderId(), now);
    Update updateSummary =
        RefundOrderTxnDdbRequestMapper.buildRefundSummaryUpdate(
            orderTable, before.getOrderedSub(), before.getStatus(), now);
    Put putOrderOutbox =
        RefundOrderTxnDdbRequestMapper.buildRefundSyncOutboxPut(orderOutboxTable, cmd, outboxId, now);

    try {
      dynamoDbClient.transactWriteItems(
          RefundOrderTxnDdbRequestMapper.buildRefundTransactWriteItems(
              updateOrder,
              updateHistory,
              updateSummary,
              putOrderOutbox));
      Map<String, AttributeValue> item =
          dynamoDbClient
              .getItem(
                  g ->
                      g.tableName(orderTable)
                          .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId()))))
              .item();
      return RefundOrderItemMapper.toOrder(item);

    } catch (TransactionCanceledException tce) {
      boolean outboxAlreadyExists = false;
      boolean orderConditionFailed = false;
      Map<String, AttributeValue> oldOrder = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 4) {
        var r0 = reasons.get(0);
        var r3 = reasons.get(3);

        if (isConditionalCheckFailed(r0.code())) {
          orderConditionFailed = true;
          oldOrder = r0.item();
        }

        if (isConditionalCheckFailed(r3.code())) {
          outboxAlreadyExists = true;
        }
      }

      if (outboxAlreadyExists) {
        if (oldOrder == null) {
          oldOrder =
              dynamoDbClient
                  .getItem(
                      b ->
                          b.tableName(orderTable)
                              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
                              .consistentRead(true))
                  .item();
        }

        String status = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);

        if ((OrderStatus.REFUNDING.getCode().equals(status)
                || OrderStatus.REFUNDED.getCode().equals(status))
            && !cmd.getIdempotencyKey()
                .equals(getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))) {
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
          oldOrder =
              dynamoDbClient
                  .getItem(
                      b ->
                          b.tableName(orderTable)
                              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
                              .consistentRead(true))
                  .item();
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

  private Order getOrder(String orderId) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                b ->
                    b.tableName(orderTable)
                        .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
                        .consistentRead(true))
            .item();
    return item == null || item.isEmpty() ? null : OrderItemMapper.toDomain(item);
  }

  private static void assertSameRefundIdempotencyKey(
      Map<String, AttributeValue> oldOrder, RefundSyncOrderCommand cmd) {
    String idempotencyKey = getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);

    if (!cmd.getIdempotencyKey().equals(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }
}
