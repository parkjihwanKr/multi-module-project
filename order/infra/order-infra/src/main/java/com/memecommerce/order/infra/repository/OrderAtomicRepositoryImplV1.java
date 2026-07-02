package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.mapper.OrderTxnRequestMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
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
          OrderDdbSchema.FIELD_CREATED_AT,
          AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      item.putIfAbsent(
          OrderDdbSchema.FIELD_UPDATED_AT,
          AttributeValue.fromN(Long.toString(now.toEpochMilli())));
      item.putIfAbsent(OrderDdbSchema.FIELD_VER, AttributeValue.fromN("0"));

      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(tableName)
              .item(item)
              .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD)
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
        OrderDdbExpressions.CONDITION_UPDATE_ON_CREATE_ALLOWED,
        Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS),
        Map.of(
            OrderDdbTokens.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode())));
  }

  @Override
  public Order markPaid(Order order) {
    validator.validateCreate(order);
    return updateFromItem(
        order,
        OrderDdbExpressions.CONDITION_MARK_PAID_ALLOWED,
        Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS),
        Map.of(
            OrderDdbTokens.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()),
            OrderDdbTokens.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode())));
  }

  @Override
  public Order markCancelled(Order order) {
    validator.validateCreate(order);
    return updateFromItem(
        order,
        OrderDdbExpressions.CONDITION_STATUS_PREPARE_OR_CANCELLED,
        Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS),
        Map.of(
            OrderDdbTokens.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()),
            OrderDdbTokens.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode())));
  }

  @Override
  public void markDeleted(Order order) {
    validator.validateCreate(order);
    updateFromItem(
        order,
        OrderDdbExpressions.CONDITION_MARK_DELETED_ALLOWED,
        Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS),
        Map.of(
            OrderDdbTokens.VALUE_CONFIRMED,
            AttributeValue.fromS(OrderStatus.CONFIRMED.getCode()),
            OrderDdbTokens.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode()),
            OrderDdbTokens.VALUE_REFUNDED,
            AttributeValue.fromS(OrderStatus.REFUNDED.getCode()),
            OrderDdbTokens.VALUE_REJECTED,
            AttributeValue.fromS(OrderStatus.REJECTED.getCode())));
  }

  @Override
  public Order markPaidIfAwaitingPayment(String orderId) {
    return markStatusIfAwaitingPayment(orderId, OrderStatus.PAID.getCode());
  }

  @Override
  public Order markStatusIfAwaitingPayment(String orderId, String nextStatus) {
    validator.validateId(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, orderId);
    OrderStatus targetStatus =
        OrderStatus.findByCodeOrName(nextStatus)
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.INVALID_STATUS));
    Instant now = Instant.now();

    try {
      Order before = findCurrent(orderId);
      if (before == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      List<TransactWriteItem> items = new ArrayList<>();
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderTxnRequestMapper.buildMarkStatusIfAwaitingPaymentUpdate(
                      tableName, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderTxnRequestMapper.buildMarkOrderHistorySummaryStatusUpdate(
                      tableName, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderTxnRequestMapper.buildOrderSummaryStatusTransitionUpdate(
                      tableName, before.getOrderedSub(), before.getStatus(), targetStatus, now))
              .build());
      if (targetStatus == OrderStatus.PAID) {
        items.add(
            TransactWriteItem.builder()
                .update(
                    OrderTxnRequestMapper.buildProductDailyPaidSummaryUpdate(
                        tableName, before.getTargetId(), now, now))
                .build());
      }

      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder().transactItems(items).build());

      Order current = findCurrent(orderId);
      if (current == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }
      return current;

    } catch (TransactionCanceledException | ConditionalCheckFailedException ex) {
      Order current = findCurrent(orderId);
      if (current != null && current.getStatus() == targetStatus) {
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

  private Order updateFromItem(
      Order order,
      String conditionExpression,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    Map<String, AttributeValue> item = OrderItemMapper.toItem(order);
    Instant now = Instant.now();

    Map<String, String> updateNames = new HashMap<>(names);
    Map<String, AttributeValue> updateValues = new HashMap<>(values);
    updateNames.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    updateNames.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    updateValues.put(
        OrderDdbTokens.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    updateValues.put(OrderDdbTokens.VALUE_INITIAL_VER, AttributeValue.fromN("0"));
    updateValues.put(OrderDdbTokens.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));
    if (order.getVer() != null) {
      updateValues.put(
          OrderDdbTokens.VALUE_EXPECTED_VER,
          AttributeValue.fromN(Long.toString(order.getVer())));
    }

    StringBuilder updateExpression = new StringBuilder(OrderDdbExpressions.UPDATE_SET_PREFIX);
    int index = 0;

    for (Map.Entry<String, AttributeValue> entry : item.entrySet()) {
      if (OrderDdbSchema.FIELD_ID.equals(entry.getKey())
          || OrderDdbSchema.FIELD_CREATED_AT.equals(entry.getKey())
          || OrderDdbSchema.FIELD_UPDATED_AT.equals(entry.getKey())
          || OrderDdbSchema.FIELD_VER.equals(entry.getKey())) {
        continue;
      }

      if (index > 0) {
        updateExpression.append(", ");
      }

      String nameToken = OrderDdbTokens.NAME_FIELD_PREFIX + index;
      String valueToken = OrderDdbTokens.VALUE_VALUE_PREFIX + index;
      updateNames.put(nameToken, entry.getKey());
      updateValues.put(valueToken, entry.getValue());
      updateExpression.append(nameToken).append(" = ").append(valueToken);
      index++;
    }

    if (index > 0) {
      updateExpression.append(", ");
    }
    updateExpression
        .append(OrderDdbTokens.NAME_UPDATED_AT)
        .append(" = ")
        .append(OrderDdbTokens.VALUE_UPDATED_AT)
        .append(", ")
        .append(OrderDdbExpressions.UPDATE_VER_INCREMENT);

    String finalConditionExpression = conditionExpression;
    if (order.getVer() != null) {
      finalConditionExpression =
          conditionExpression + " AND " + OrderDdbExpressions.CONDITION_VERSION_MATCH;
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
