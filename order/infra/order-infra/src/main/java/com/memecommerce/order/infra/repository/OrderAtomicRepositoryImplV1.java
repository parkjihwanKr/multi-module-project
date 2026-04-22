package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import com.memecommerce.order.infra.mapper.OrderItemMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class OrderAtomicRepositoryImplV1 implements OrderAtomicRepositoryV1 {

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final OrderValidator validator;

  public OrderAtomicRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, OrderValidator validator) {
    this.table = table;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  @Override
  public Order updatePaidStatus(String orderId) {
    if (orderId == null || orderId.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(orderId))
        .updateExpression(OrderDdbConstants.UPDATE_SET_STATUS)
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS))
        .expressionAttributeValues(Map.of(
            OrderDdbConstants.VALUE_STATUS, AttributeValue.fromS(OrderStatus.PAID.getCode())))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return OrderItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command, Instant now) {
    // 1) 소프트 딜리트/재활성화 검증
    validator.validDeleteOrRestore(command.getId(), now);

    // 2) DDB Update 요청 조립
    UpdateItemRequest request = buildDeleteRestoreRequest(command, now);
    try {

      // 3) DDB Update 요청
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Map<String, AttributeValue> pk(String id) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id));
    return key;
  }

  private UpdateItemRequest buildDeleteRestoreRequest(DeleteRestoreCommand command, Instant now) {
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_DELETED_AT, OrderDdbConstants.FIELD_DELETED_AT);
    names.put(OrderDdbConstants.NAME_IS_DELETED, OrderDdbConstants.FIELD_IS_DELETED);
    names.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);
    names.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()));
    values.put(OrderDdbConstants.VALUE_FLAG, AttributeValue.fromBool(command.isFlag()));
    values.put(OrderDdbConstants.VALUE_EXPECTED_FLAG, AttributeValue.fromBool(!command.isFlag()));
    values.put(OrderDdbConstants.VALUE_EXPECTED_VER, AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(OrderDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    UpdateItemRequest.Builder builder = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(command.getId()))
        .expressionAttributeNames(names)
        .expressionAttributeValues(values);

    if (command.isFlag()) {
      values.put(OrderDdbConstants.VALUE_DELETED_AT, AttributeValue.fromS(now.toString()));
      builder.conditionExpression(
          OrderDdbConstants.CONDITION_SOFT_DELETE_ALLOWED
              + " AND " + OrderDdbConstants.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbConstants.UPDATE_SET_SOFT_DELETE_FIELDS);
    } else {
      builder.conditionExpression(
          OrderDdbConstants.CONDITION_RESTORE_ALLOWED
              + " AND " + OrderDdbConstants.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbConstants.UPDATE_RESTORE_FIELDS);
    }

    return builder.build();
  }
}
