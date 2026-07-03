package com.memecommerce.order.infra.repository;

import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isIdempotentPutConflict;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toPatchTxnResult;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.mapper.OrderTxnRequestMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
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
}
