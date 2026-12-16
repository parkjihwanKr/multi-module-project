package com.memecommerce.order.infra.prepare.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport;
import com.memecommerce.order.infra.prepare.mapper.PrepareOrderDdbRequestMapper;
import com.memecommerce.order.infra.prepare.validator.PrepareOrderValidator;
import com.memecommerce.order.port.service.OrderLineServiceV1;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class PrepareOrderDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PrepareOrderValidator validator;
  private final OrderLineServiceV1 lineService;

  public PrepareOrderDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, PrepareOrderValidator validator) {
    this(dynamoDbClient, table, validator, null);
  }

  public PrepareOrderDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String table,
      PrepareOrderValidator validator,
      OrderLineServiceV1 lineService) {
    this.lineService = lineService;
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public Optional<Order> existingOrderOpt(String targetId, String orderedSub) {
    validator.validateExistingOrder(targetId, orderedSub);

    QueryResponse response =
        dynamoDbClient.query(
            PrepareOrderDdbRequestMapper.buildExistingOrderOptQuery(this.table, orderedSub, targetId));

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  public void prepareNew(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    try {
      dynamoDbClient.transactWriteItems(
          PrepareOrderDdbRequestMapper.buildPrepareNewTransactWriteItems(this.table, cmd, now));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update reuseUpdate = PrepareOrderDdbRequestMapper.buildPrepareReuseUpdate(table, cmd, now);

    try {
      dynamoDbClient.updateItem(
          r ->
              r.tableName(table)
                  .key(
                      Map.of(
                          OrderDdbSchema.FIELD_ID, OrderTxnDdbSupport.s(cmd.getCurrentOrderId())))
                  .updateExpression(reuseUpdate.updateExpression())
                  .conditionExpression(reuseUpdate.conditionExpression())
                  .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
                  .expressionAttributeValues(reuseUpdate.expressionAttributeValues()));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void prepareOverwrite(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update cancelOld = PrepareOrderDdbRequestMapper.buildPrepareOverwriteCancelUpdate(table, cmd, now);
    Put putNew = PrepareOrderDdbRequestMapper.buildPrepareOrderPut(table, cmd, now);

    try {
      dynamoDbClient.transactWriteItems(
          PrepareOrderDdbRequestMapper.buildPrepareOverwriteTransactWriteItems(
              cancelOld,
              putNew,
              this.table,
              cmd,
              now));

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public Optional<Order> getPreparedOrder(String id) {
    return lineService.get(id);
  }

  public Order prepareLines(Order order) {
    return lineService.prepare(order);
  }
}
