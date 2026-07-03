package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class OrderAtomicRepositoryImplV1 {

  private final String tableName;
  private final DynamoDbClient dynamoDbClient;
  private final OrderValidator validator;

  public OrderAtomicRepositoryImplV1(
      String tableName,
      DynamoDbClient dynamoDbClient,
      OrderValidator validator) {
    this.tableName = OrderRepositorySupport.requireTable(tableName);
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  public void softDeleteOrRestore(DeleteRestoreCommand command, Instant now) {
    validator.validateDeleteOrRestore(command, now);

    try {
      dynamoDbClient.updateItem(buildDeleteRestoreRequest(command, now));
    } catch (Exception ex) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private UpdateItemRequest buildDeleteRestoreRequest(DeleteRestoreCommand command, Instant now) {
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbTokens.NAME_DELETED_AT, OrderDdbSchema.FIELD_DELETED_AT);
    names.put(OrderDdbTokens.NAME_IS_DELETED, OrderDdbSchema.FIELD_IS_DELETED);
    names.put(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        OrderDdbTokens.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(OrderDdbTokens.VALUE_FLAG, AttributeValue.fromBool(command.isFlag()));
    values.put(OrderDdbTokens.VALUE_EXPECTED_FLAG, AttributeValue.fromBool(!command.isFlag()));
    values.put(
        OrderDdbTokens.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(OrderDdbTokens.VALUE_CONFIRMED, AttributeValue.fromS(OrderStatus.CONFIRMED.getCode()));
    values.put(OrderDdbTokens.VALUE_CANCELLED, AttributeValue.fromS(OrderStatus.CANCELLED.getCode()));
    values.put(OrderDdbTokens.VALUE_REFUNDED, AttributeValue.fromS(OrderStatus.REFUNDED.getCode()));
    values.put(OrderDdbTokens.VALUE_REJECTED, AttributeValue.fromS(OrderStatus.REJECTED.getCode()));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(OrderRepositorySupport.pk(command.getId()))
            .expressionAttributeNames(names)
            .expressionAttributeValues(values);

    if (command.isFlag()) {
      values.put(
          OrderDdbTokens.VALUE_DELETED_AT,
          AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      builder.conditionExpression(
          OrderDdbExpressions.CONDITION_SOFT_DELETE_ALLOWED
              + " AND "
              + OrderDdbExpressions.CONDITION_MARK_DELETED_ALLOWED
              + " AND "
              + OrderDdbExpressions.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbExpressions.UPDATE_SET_SOFT_DELETE_FIELDS);
    } else {
      builder.conditionExpression(
          OrderDdbExpressions.CONDITION_RESTORE_ALLOWED
              + " AND "
              + OrderDdbExpressions.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbExpressions.UPDATE_RESTORE_FIELDS);
    }

    return builder.build();
  }
}
