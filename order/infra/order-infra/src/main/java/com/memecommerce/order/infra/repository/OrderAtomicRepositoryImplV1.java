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
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class OrderAtomicRepositoryImplV1 implements OrderAtomicRepositoryV1 {

  private final String tableName;
  private final DynamoDbClient dynamoDbClient;
  private final DynamoDbTable<Order> table;
  private final OrderValidator validator;

  public OrderAtomicRepositoryImplV1(
      String tableName,
      DynamoDbClient dynamoDbClient,
      DynamoDbEnhancedClient enhancedClient,
      OrderValidator validator) {
    this.tableName = tableName;
    this.dynamoDbClient = dynamoDbClient;
    this.table = enhancedClient.table(tableName, TableSchema.fromImmutableClass(Order.class));
    this.validator = validator;
  }

  @Override
  public void prepare(Order order) {
    assertKeys(order.getId());
    table.putItem(
        request -> request.item(order).conditionExpression(idNotExistsExpression()));
  }

  @Override
  public Order updateOnCreate(Order order) {
    Expression condition =
        Expression.builder()
            .expression("attribute_exists(#id) AND #status = :prepare")
            .putExpressionName("#id", OrderDdbConstants.FIELD_ID)
            .putExpressionName("#status", OrderDdbConstants.FIELD_STATUS)
            .putExpressionValue(":prepare", AttributeValue.fromS(OrderStatus.PREPARE.getCode()))
            .build();

    return table.updateItem(
        request ->
            request.item(order).ignoreNulls(true).conditionExpression(condition));
  }

  @Override
  public Order markPaid(Order order) {
    Expression condition =
        Expression.builder()
            .expression("attribute_exists(#id) AND (#status = :prepare OR #status = :cancelled)")
            .putExpressionName("#id", OrderDdbConstants.FIELD_ID)
            .putExpressionName("#status", OrderDdbConstants.FIELD_STATUS)
            .putExpressionValue(":prepare", AttributeValue.fromS(OrderStatus.PREPARE.getCode()))
            .putExpressionValue(":cancelled", AttributeValue.fromS(OrderStatus.CANCELLED.getCode()))
            .build();

    return table.updateItem(
        UpdateItemEnhancedRequest.builder(Order.class)
            .item(order)
            .ignoreNulls(true)
            .conditionExpression(condition)
            .build());
  }

  @Override
  public Order markCancelled(Order order) {
    Expression condition =
        Expression.builder()
            .expression("#status IN (:prepare, :cancelled)")
            .putExpressionName("#status", OrderDdbConstants.FIELD_STATUS)
            .putExpressionValue(":prepare", AttributeValue.fromS(OrderStatus.PREPARE.getCode()))
            .putExpressionValue(":cancelled", AttributeValue.fromS(OrderStatus.CANCELLED.getCode()))
            .build();

    return table.updateItem(
        request -> request.item(order).ignoreNulls(true).conditionExpression(condition));
  }

  @Override
  public void markDeleted(Order order) {
    Expression condition =
        Expression.builder()
            .expression("#status IN (:completed, :refunded, :rejected)")
            .putExpressionName("#status", OrderDdbConstants.FIELD_STATUS)
            .putExpressionValue(":completed", AttributeValue.fromS(OrderStatus.COMPLETED.getCode()))
            .putExpressionValue(":refunded", AttributeValue.fromS(OrderStatus.REFUNDED.getCode()))
            .putExpressionValue(":rejected", AttributeValue.fromS(OrderStatus.REJECTED.getCode()))
            .build();

    table.updateItem(
        request -> request.item(order).ignoreNulls(true).conditionExpression(condition));
  }

  @Override
  public Order markPaidIfAwaitingPayment(String orderId) {
    assertKeys(orderId);

    Instant now = Instant.now();

    Map<String, String> names = new HashMap<>();
    names.put("#status", OrderDdbConstants.FIELD_STATUS);
    names.put("#paidAt", OrderDdbConstants.FIELD_PAID_AT);
    names.put("#updatedAt", OrderDdbConstants.FIELD_UPDATED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":paid", AttributeValue.fromS(OrderStatus.PAID.getCode()));
    values.put(":prepare", AttributeValue.fromS(OrderStatus.PREPARE.getCode()));
    values.put(":paymentPending", AttributeValue.fromS(OrderStatus.PAYMENT_PENDING.getCode()));
    values.put(":paidAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(pk(orderId))
            .updateExpression("SET #status = :paid, #paidAt = :paidAt, #updatedAt = :updatedAt")
            .conditionExpression(
                "attribute_exists(" + OrderDdbConstants.FIELD_ID + ") "
                    + "AND (#status = :prepare OR #status = :paymentPending)")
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
    validator.validDeleteOrRestore(command.getId(), now);

    UpdateItemRequest request = buildDeleteRestoreRequest(command, now);
    try {
      dynamoDbClient.updateItem(request);
    } catch (Exception ex) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Order findCurrent(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder().tableName(tableName).key(pk(id)).build())
            .item();
    if (item == null || item.isEmpty()) {
      return null;
    }
    return OrderItemMapper.toDomain(item);
  }

  private Map<String, AttributeValue> pk(String id) {
    return Map.of(OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id));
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
    values.put(
        OrderDdbConstants.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(OrderDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(pk(command.getId()))
            .expressionAttributeNames(names)
            .expressionAttributeValues(values);

    if (command.isFlag()) {
      values.put(OrderDdbConstants.VALUE_DELETED_AT, AttributeValue.fromS(now.toString()));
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

  private static Expression idNotExistsExpression() {
    return Expression.builder()
        .expression("attribute_not_exists(#id)")
        .putExpressionName("#id", OrderDdbConstants.FIELD_ID)
        .build();
  }

  private static Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }

  private static void assertKeys(String pk) {
    if (pk == null || pk.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
  }
}
