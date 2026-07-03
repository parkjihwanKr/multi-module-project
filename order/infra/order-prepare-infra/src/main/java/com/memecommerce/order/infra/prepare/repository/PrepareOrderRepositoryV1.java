package com.memecommerce.order.infra.prepare.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport;
import com.memecommerce.order.infra.prepare.ampper.PrepareOrderRequestMapper;
import com.memecommerce.order.infra.prepare.validator.PrepareOrderValidator;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class PrepareOrderRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PrepareOrderValidator validator;

  public PrepareOrderRepositoryV1(
      DynamoDbClient dynamoDbClient, String table, PrepareOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public Optional<Order> existingOrderOpt(String targetId, String orderedSub) {
    validator.validateExistingOrder(targetId, orderedSub);

    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.ORDERED_SUB_TARGET_ID_INDEX)
                .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB_TARGET_ID)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbTokens.VALUE_ORDERED_SUB,
                        AttributeValue.fromS(orderedSub),
                        OrderDdbTokens.VALUE_TARGET_ID,
                        AttributeValue.fromS(targetId)))
                .limit(1)
                .build());

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  public void prepareNew(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    try {
      dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder()
                  .put(PrepareOrderRequestMapper.buildPrepareOrderPut(table, cmd, now))
                  .build(),
              TransactWriteItem.builder()
                  .put(PrepareOrderRequestMapper.buildPrepareOrderHistorySummaryPut(
                      table, cmd, now))
                  .build(),
              TransactWriteItem.builder()
                  .update(PrepareOrderRequestMapper.buildCreateOrderSummaryUpdate(
                      table, cmd, now))
                  .build())
          .build());

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    validator.validatePrepare(cmd, now);

    Update reuseUpdate = PrepareOrderRequestMapper.buildPrepareReuseUpdate(table, cmd, now);

    try {
      dynamoDbClient.updateItem(r -> r.tableName(table)
          .key(Map.of(OrderDdbSchema.FIELD_ID, OrderTxnDdbSupport.s(cmd.getCurrentOrderId())))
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

    Update cancelOld = PrepareOrderRequestMapper.buildPrepareOverwriteCancelUpdate(
        table, cmd, now);
    Put putNew = PrepareOrderRequestMapper.buildPrepareOrderPut(table, cmd, now);

    try {
      dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(cancelOld).build(),
              TransactWriteItem.builder().put(putNew).build(),
              TransactWriteItem.builder()
                  .put(PrepareOrderRequestMapper.buildPrepareOrderHistorySummaryPut(
                      table, cmd, now))
                  .build(),
              TransactWriteItem.builder()
                  .update(PrepareOrderRequestMapper.buildCreateOrderSummaryUpdate(
                      table, cmd, now))
                  .build())
          .build());

    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
