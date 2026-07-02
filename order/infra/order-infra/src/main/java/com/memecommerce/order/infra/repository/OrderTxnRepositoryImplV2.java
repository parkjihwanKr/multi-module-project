package com.memecommerce.order.infra.repository;

import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toOrder;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toPatchTxnResult;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.generateOutboxId;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isConditionalCheckFailed;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isIdempotentPutConflict;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.validRefundPrefix;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.outbox.OrderOutbox;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.mapper.OrderTxnRequestMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class OrderTxnRepositoryImplV2 implements OrderTxnRepositoryV2 {

  private final DynamoDbClient dynamoDb;
  private final String orderTable;
  private final String orderOutboxTable;
  private final OrderValidator validator;

  public OrderTxnRepositoryImplV2(
      DynamoDbClient dynamoDb,
      String orderTable,
      String orderOutboxTable,
      OrderValidator validator) {

    this.dynamoDb = OrderRepositorySupport.requireDynamoDbClient(dynamoDb);

    this.orderTable = OrderRepositorySupport.requireTable(orderTable);
    this.orderOutboxTable = OrderRepositorySupport.requireTable(orderOutboxTable);

    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public void prepareNew(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder()
                  .put(OrderTxnRequestMapper.buildPrepareOrderPut(orderTable, cmd, now))
                  .build(),
              TransactWriteItem.builder()
                  .put(OrderTxnRequestMapper.buildPrepareOrderHistorySummaryPut(
                      orderTable, cmd, now))
                  .build(),
              TransactWriteItem.builder()
                  .update(OrderTxnRequestMapper.buildCreateOrderSummaryUpdate(
                      orderTable, cmd, now))
                  .build())
          .build());

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update reuseUpdate = OrderTxnRequestMapper.buildPrepareReuseUpdate(orderTable, cmd, now);

    try {
      dynamoDb.updateItem(r -> r.tableName(orderTable)
          .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getCurrentOrderId())))
          .updateExpression(reuseUpdate.updateExpression())
          .conditionExpression(reuseUpdate.conditionExpression())
          .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
          .expressionAttributeValues(reuseUpdate.expressionAttributeValues()));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    validator.validatePatch(cmd, now);

    Update patchUpdate = OrderTxnRequestMapper.buildPatchPaymentUpdate(orderTable, cmd, now);

    try {
      Map<String, AttributeValue> updated = dynamoDb.updateItem(r -> r
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
              .updateExpression(patchUpdate.updateExpression())
              .conditionExpression(patchUpdate.conditionExpression())
              .expressionAttributeNames(patchUpdate.expressionAttributeNames())
              .expressionAttributeValues(patchUpdate.expressionAttributeValues())
              .returnValues(ReturnValue.ALL_NEW))
          .attributes();

      return toPatchTxnResult(updated);

    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void prepareOverwrite(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update cancelOld = OrderTxnRequestMapper.buildPrepareOverwriteCancelUpdate(
        orderTable, cmd, now);
    Put putNew = OrderTxnRequestMapper.buildPrepareOrderPut(orderTable, cmd, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(cancelOld).build(),
              TransactWriteItem.builder().put(putNew).build(),
              TransactWriteItem.builder()
                  .put(OrderTxnRequestMapper.buildPrepareOrderHistorySummaryPut(
                      orderTable, cmd, now))
                  .build(),
              TransactWriteItem.builder()
                  .update(OrderTxnRequestMapper.buildCreateOrderSummaryUpdate(
                      orderTable, cmd, now))
                  .build())
          .build());

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order cancel(CancelTxnCommand cmd, Instant now) {
    validator.validateCancel(cmd, now);

    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    Update updateOrder = OrderTxnRequestMapper.buildCancelOrderUpdate(orderTable, cmd, now);
    Put putOutbox = OrderTxnRequestMapper.buildCancelOutboxPut(
        orderOutboxTable, cmd, outboxId, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updateOrder).build(),
              TransactWriteItem.builder().put(putOutbox).build())
          .build());

      Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
          .item();

      return toOrder(item);

    } catch (TransactionCanceledException tce) {
      Map<String, AttributeValue> orderItem = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId())))
              .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY)
              .expressionAttributeNames(Map.of(
                  OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                  OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                  OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
          .item();

      if (orderItem == null || orderItem.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String storedSub = getS(orderItem.get(OrderDdbSchema.FIELD_ORDERED_SUB));
      String storedStatus = getS(orderItem.get(OrderDdbSchema.FIELD_STATUS));
      String storedIdem = getS(orderItem.get(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY));

      if (storedSub != null && !storedSub.equals(cmd.getOrderedSub())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
      }

      if (!OrderStatus.PAYMENT_PENDING.getCode().equals(storedStatus)
          && !OrderStatus.CANCELLED.getCode().equals(storedStatus)) {
        throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
      }

      if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      Map<String, AttributeValue> outboxItem = dynamoDb.getItem(g -> g
              .tableName(orderOutboxTable)
              .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId))))
          .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        Map<String, AttributeValue> fullOrder = dynamoDb.getItem(g -> g
                .tableName(orderTable)
                .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
            .item();
        return toOrder(fullOrder);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    }
  }

  @Override
  public void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now) {
    validator.validateOutbox(c, now);

    Put put = OrderTxnRequestMapper.buildPrepareOutboxPut(orderOutboxTable, c, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (TransactionCanceledException tce) {
      if (isIdempotentPutConflict(tce)) {
        return;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxPublished(String outboxId, Instant now) {
    // 1) PENDING Outbox瑜?PUBLISHED ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update upd = OrderTxnRequestMapper.buildOutboxPublishedUpdate(
        orderOutboxTable, outboxId, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxProcessing(String outboxId, Instant now) {
    Update upd = OrderTxnRequestMapper.buildOutboxProcessingUpdate(
        orderOutboxTable, outboxId, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxDone(String outboxId, Instant now) {
    Update upd = OrderTxnRequestMapper.buildOutboxDoneUpdate(orderOutboxTable, outboxId, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxDone(String orderId, String refundIdemKey, String outboxId, Instant now) {
    Update updOrder = OrderTxnRequestMapper.buildRefundDoneOrderUpdate(
        orderTable, orderId, refundIdemKey, now);
    Update updOutbox = OrderTxnRequestMapper.buildRefundDoneOutboxUpdate(
        orderOutboxTable, outboxId, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updOrder).build(),
              TransactWriteItem.builder().update(updOutbox).build())
          .build());
      return;

    } catch (TransactionCanceledException tce) {
      boolean orderCondFailed = false;
      boolean outboxCondFailed = false;

      Map<String, AttributeValue> oldOrder = null;
      Map<String, AttributeValue> oldOutbox = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        if (r0 != null
            && isConditionalCheckFailed(r0.code())) {
          orderCondFailed = true;
          oldOrder = r0.item();
        }

        if (r1 != null
            && isConditionalCheckFailed(r1.code())) {
          outboxCondFailed = true;
          oldOutbox = r1.item();
        }

        if ((r0 != null && r0.code() != null
            && !isConditionalCheckFailed(r0.code()))
            || (r1 != null && r1.code() != null
            && !isConditionalCheckFailed(r1.code()))) {
          throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        }
      } else {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      if (oldOrder == null) {
        oldOrder = dynamoDb.getItem(b -> b
            .tableName(orderTable)
            .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
            .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS_IDEMPOTENCY_KEY)
            .expressionAttributeNames(Map.of(
                OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))
            .consistentRead(true)
        ).item();
      }

      if (oldOrder == null || oldOrder.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String st = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);
      String idem = getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);

      boolean orderAlreadyRefunded =
          OrderStatus.REFUNDED.getCode().equals(st) && refundIdemKey.equals(idem);

      if (oldOutbox == null) {
        oldOutbox = dynamoDb.getItem(b -> b
            .tableName(orderOutboxTable)
            .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
            .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS)
            .expressionAttributeNames(Map.of(
                OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS))
            .consistentRead(true)
        ).item();
      }

      boolean outboxAlreadyDone = false;
      if (oldOutbox != null && !oldOutbox.isEmpty()) {
        String outboxSt = getS(oldOutbox, OrderDdbSchema.OUTBOX_FIELD_STATUS);
        outboxAlreadyDone = OrderOutboxStatus.DONE.getCode().equals(outboxSt);
      }

      if ((orderCondFailed && orderAlreadyRefunded) || (outboxCondFailed && outboxAlreadyDone)) {
        return;
      }

      if (orderCondFailed) {
        if (!refundIdemKey.equals(idem)) {
          throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        }
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      if (outboxCondFailed && !outboxAlreadyDone) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    Update upd = OrderTxnRequestMapper.buildOutboxFailedUpdate(
        orderOutboxTable, outboxId, lastError, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      dynamoDb.updateItem(r -> r
          .tableName(orderOutboxTable)
          .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
          .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_PROCESSING)
          .conditionExpression(OrderDdbExpressions.CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED)
          .expressionAttributeNames(Map.of(
              OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
              OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
              OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT
          ))
          .expressionAttributeValues(Map.of(
              OrderDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
              OrderDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
              OrderDdbTokens.VALUE_FAILED, s(OrderDdbSchema.OUTBOX_STATUS_FAILED),
              OrderDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
              OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())
          ))
      );

      return true;

    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  @Override
  public Order refundSync(RefundSyncOrderCommand cmd, Instant now) {
    validator.validateRefund(cmd, now);

    validRefundPrefix(cmd.getIdempotencyKey());

    final String outboxId = generateOutboxId(
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), cmd.getOrderId());
    Update updateOrder = OrderTxnRequestMapper.buildRefundSyncOrderUpdate(orderTable, cmd, now);
    Put putOrderOutbox = OrderTxnRequestMapper.buildRefundSyncOutboxPut(
        orderOutboxTable, cmd, outboxId, now);

    try {
      dynamoDb.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updateOrder).build(),
                  TransactWriteItem.builder().put(putOrderOutbox).build()
              )
              .build()
      );
      Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId()))))
          .item();
      return toOrder(item);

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
          oldOrder = dynamoDb.getItem(b -> b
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
          return toOrder(oldOrder);
        }

        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      if (orderConditionFailed) {
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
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
          return toOrder(oldOrder);
        }

        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void putOutboxRequested(PatchTxnCommand command, Instant now) {
    validator.validatePaymentConfirmedOutbox(command, now);

    Put put = OrderTxnRequestMapper.buildPaymentConfirmedOutboxPut(orderOutboxTable, command, now);

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (TransactionCanceledException tce) {
      if (isIdempotentPutConflict(tce)) {
        return;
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
