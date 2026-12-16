package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.infra.mapper.OrderTxnDdbRequestMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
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
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isIdempotentPutConflict;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toPatchTxnResult;

public class OrderTxnDdbAdapterV1 {

  private final DynamoDbClient dynamoDb;
  private final String orderTable;
  private final String orderOutboxTable;
  private final OrderValidator validator;

  public OrderTxnDdbAdapterV1(
      DynamoDbClient dynamoDb,
      String orderTable,
      String orderOutboxTable,
      OrderValidator validator) {

    this.dynamoDb = OrderDdbAdapterSupport.requireDynamoDbClient(dynamoDb);

    this.orderTable = OrderDdbAdapterSupport.requireTable(orderTable);
    this.orderOutboxTable = OrderDdbAdapterSupport.requireTable(orderOutboxTable);

    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  public void prepareNew(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    try {
      dynamoDb.transactWriteItems(
          OrderTxnDdbRequestMapper.buildPrepareNewTransactWriteItems(this.orderTable, cmd, now));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update reuseUpdate = OrderTxnDdbRequestMapper.buildPrepareReuseUpdate(orderTable, cmd, now);

    try {
      dynamoDb.updateItem(
          r ->
              r.tableName(orderTable)
                  .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getCurrentOrderId())))
                  .updateExpression(reuseUpdate.updateExpression())
                  .conditionExpression(reuseUpdate.conditionExpression())
                  .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
                  .expressionAttributeValues(reuseUpdate.expressionAttributeValues()));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    validator.validatePatch(cmd, now);

    Update patchUpdate = OrderTxnDdbRequestMapper.buildPatchPaymentUpdate(orderTable, cmd, now);

    try {
      Map<String, AttributeValue> updated =
          dynamoDb
              .updateItem(
                  r ->
                      r.tableName(orderTable)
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

  public void prepareOverwrite(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update cancelOld =
        OrderTxnDdbRequestMapper.buildPrepareOverwriteCancelUpdate(orderTable, cmd, now);
    Put putNew = OrderTxnDdbRequestMapper.buildPrepareOrderPut(orderTable, cmd, now);

    try {
      dynamoDb.transactWriteItems(
          OrderTxnDdbRequestMapper.buildPrepareOverwriteTransactWriteItems(
              cancelOld,
              putNew,
              this.orderTable,
              cmd,
              now));

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now) {
    validator.validateOutbox(c, now);

    Put put = OrderTxnDdbRequestMapper.buildPrepareOutboxPut(orderOutboxTable, c, now);

    try {
      dynamoDb.transactWriteItems(
          OrderTxnDdbRequestMapper.buildPutPrepareOutboxRequestedTransactWriteItems(put));

    } catch (TransactionCanceledException tce) {
      if (isIdempotentPutConflict(tce)) {
        return;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
