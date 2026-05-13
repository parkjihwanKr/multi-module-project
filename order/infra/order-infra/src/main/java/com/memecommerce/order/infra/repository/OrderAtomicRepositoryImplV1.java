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
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class OrderAtomicRepositoryImplV1 implements OrderAtomicRepositoryV1 {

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

  @Override
  public void prepare(Order order) {
    validator.validateCreate(order);

    try {
      Instant now = Instant.now();
      Map<String, AttributeValue> item = OrderItemMapper.toItem(order);
      item.putIfAbsent(
          OrderDdbConstants.FIELD_CREATED_AT,
          AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      item.putIfAbsent(
          OrderDdbConstants.FIELD_UPDATED_AT,
          AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      item.putIfAbsent(OrderDdbConstants.FIELD_VER, AttributeValue.fromN("0"));

      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(tableName)
              .item(item)
              .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD)
              .build());

    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order updateOnCreate(Order order) {
    validator.validateCreate(order);
    return updateFromItem(
        order,
        OrderDdbConstants.CONDITION_UPDATE_ON_CREATE_ALLOWED,
        Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode())));
  }

  @Override
  public Order markPaid(Order order) {
    validator.validateCreate(order);
    return updateFromItem(
        order,
        OrderDdbConstants.CONDITION_MARK_PAID_ALLOWED,
        Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()),
            OrderDdbConstants.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode())));
  }

  @Override
  public Order markCancelled(Order order) {
    validator.validateCreate(order);
    return updateFromItem(
        order,
        OrderDdbConstants.CONDITION_STATUS_PREPARE_OR_CANCELLED,
        Map.of(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()),
            OrderDdbConstants.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode())));
  }

  @Override
  public void markDeleted(Order order) {
    validator.validateCreate(order);
    updateFromItem(
        order,
        OrderDdbConstants.CONDITION_MARK_DELETED_ALLOWED,
        Map.of(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_COMPLETED,
            AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
            OrderDdbConstants.VALUE_REFUNDED,
            AttributeValue.fromS(OrderStatus.REFUNDED.getCode()),
            OrderDdbConstants.VALUE_REJECTED,
            AttributeValue.fromS(OrderStatus.REJECTED.getCode())));
  }

  @Override
  public Order markPaidIfAwaitingPayment(String orderId) {
    validator.validateId(OrderDdbConstants.OUTBOX_FIELD_ORDER_ID, orderId);
    Instant now = Instant.now();

    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS);
    names.put(OrderDdbConstants.NAME_PAID_AT, OrderDdbConstants.FIELD_PAID_AT);
    names.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);
    names.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbConstants.VALUE_PAID, AttributeValue.fromS(OrderStatus.PAID.getCode()));
    values.put(OrderDdbConstants.VALUE_PREPARE, AttributeValue.fromS(OrderStatus.PREPARE.getCode()));
    values.put(
        OrderDdbConstants.VALUE_PAYMENT_PENDING,
        AttributeValue.fromS(OrderStatus.PAYMENT_PENDING.getCode()));
    values.put(
        OrderDdbConstants.VALUE_PAID_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(
        OrderDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(OrderDdbConstants.VALUE_INITIAL_VER, AttributeValue.fromN("0"));
    values.put(OrderDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(OrderRepositorySupport.pk(orderId))
            .updateExpression(OrderDdbConstants.UPDATE_SET_MARK_PAID_IF_AWAITING_PAYMENT)
            .conditionExpression(OrderDdbConstants.CONDITION_MARK_PAID_IF_AWAITING_PAYMENT)
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return OrderItemMapper.toDomain(response.attributes());
    } catch (Exception ex) {
      Order current = findCurrent(orderId);
      if (current != null && current.getStatus() == OrderStatus.PAID) {
        return current;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command, Instant now) {
    validator.validateDeleteOrRestore(command, now);

    try {
      dynamoDbClient.updateItem(buildDeleteRestoreRequest(command, now));
    } catch (Exception ex) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Order findCurrent(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(tableName)
                    .key(OrderRepositorySupport.pk(id))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return null;
    return OrderItemMapper.toDomain(item);
  }

  private UpdateItemRequest buildDeleteRestoreRequest(DeleteRestoreCommand command, Instant now) {
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_DELETED_AT, OrderDdbConstants.FIELD_DELETED_AT);
    names.put(OrderDdbConstants.NAME_IS_DELETED, OrderDdbConstants.FIELD_IS_DELETED);
    names.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);
    names.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        OrderDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(OrderDdbConstants.VALUE_FLAG, AttributeValue.fromBool(command.isFlag()));
    values.put(OrderDdbConstants.VALUE_EXPECTED_FLAG, AttributeValue.fromBool(!command.isFlag()));
    values.put(
        OrderDdbConstants.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(OrderDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(OrderRepositorySupport.pk(command.getId()))
            .expressionAttributeNames(names)
            .expressionAttributeValues(values);

    if (command.isFlag()) {
      values.put(
          OrderDdbConstants.VALUE_DELETED_AT,
          AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      builder.conditionExpression(
          OrderDdbConstants.CONDITION_SOFT_DELETE_ALLOWED
              + " AND "
              + OrderDdbConstants.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbConstants.UPDATE_SET_SOFT_DELETE_FIELDS);
    } else {
      builder.conditionExpression(
          OrderDdbConstants.CONDITION_RESTORE_ALLOWED
              + " AND "
              + OrderDdbConstants.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbConstants.UPDATE_RESTORE_FIELDS);
    }

    return builder.build();
  }

  private Order updateFromItem(
      Order order,
      String conditionExpression,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    Map<String, AttributeValue> item = OrderItemMapper.toItem(order);
    Instant now = Instant.now();

    Map<String, String> updateNames = new HashMap<>(names);
    Map<String, AttributeValue> updateValues = new HashMap<>(values);
    updateNames.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);
    updateNames.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);
    updateValues.put(
        OrderDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    updateValues.put(OrderDdbConstants.VALUE_INITIAL_VER, AttributeValue.fromN("0"));
    updateValues.put(OrderDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));
    if (order.getVer() != null) {
      updateValues.put(
          OrderDdbConstants.VALUE_EXPECTED_VER,
          AttributeValue.fromN(Long.toString(order.getVer())));
    }

    StringBuilder updateExpression = new StringBuilder(OrderDdbConstants.UPDATE_SET_PREFIX);
    int index = 0;

    for (Map.Entry<String, AttributeValue> entry : item.entrySet()) {
      if (OrderDdbConstants.FIELD_ID.equals(entry.getKey())
          || OrderDdbConstants.FIELD_CREATED_AT.equals(entry.getKey())
          || OrderDdbConstants.FIELD_UPDATED_AT.equals(entry.getKey())
          || OrderDdbConstants.FIELD_VER.equals(entry.getKey())) {
        continue;
      }

      if (index > 0) {
        updateExpression.append(", ");
      }

      String nameToken = OrderDdbConstants.NAME_FIELD_PREFIX + index;
      String valueToken = OrderDdbConstants.VALUE_VALUE_PREFIX + index;
      updateNames.put(nameToken, entry.getKey());
      updateValues.put(valueToken, entry.getValue());
      updateExpression.append(nameToken).append(" = ").append(valueToken);
      index++;
    }

    if (index > 0) {
      updateExpression.append(", ");
    }
    updateExpression
        .append(OrderDdbConstants.NAME_UPDATED_AT)
        .append(" = ")
        .append(OrderDdbConstants.VALUE_UPDATED_AT)
        .append(", ")
        .append(OrderDdbConstants.UPDATE_VER_INCREMENT);

    String finalConditionExpression = conditionExpression;
    if (order.getVer() != null) {
      finalConditionExpression =
          conditionExpression + " AND " + OrderDdbConstants.CONDITION_VERSION_MATCH;
    }

    try {
      UpdateItemResponse response =
          dynamoDbClient.updateItem(
              UpdateItemRequest.builder()
                  .tableName(tableName)
                  .key(OrderRepositorySupport.pk(order.getId()))
                  .updateExpression(updateExpression.toString())
                  .conditionExpression(finalConditionExpression)
                  .expressionAttributeNames(updateNames)
                  .expressionAttributeValues(updateValues)
                  .returnValues(ReturnValue.ALL_NEW)
                  .build());

      return OrderItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
