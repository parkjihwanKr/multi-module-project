package com.memecommerce.infra.order.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.repository.OrderRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.annotations.NotNull;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

public class OrderRepositoryImplV1 implements OrderRepositoryV1 {
  private final DynamoDbTable<Order> table;

  public OrderRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Order.class));
  }

  @Override
  public void createOne(@NotNull Order order) {
    assertKeys(order.getId());
    // 조건부 Put — id 중복 방지
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#id)")
        .putExpressionName("#id", "id")
        .build();
    // 위쪽에 ConditionCheckFailException 처리 존재
    table.putItem(r -> r.item(order).conditionExpression(notExists));
  }

  @Override
  public Optional<Order> findById(@NotNull String id) {
    assertKeys(id);
    return Optional.ofNullable(table.getItem(initKey(id)));
  }

  @Override
  public Order markPaid(Order partial) {

    Expression cond = Expression.builder()
        .expression("attribute_exists(#id) AND (#status = :pending OR #status = :cancelled)")
        .putExpressionName("#id", "id")
        .putExpressionName("#status", "status")
        .putExpressionValue(":pending", AttributeValue.fromS(OrderStatus.PAYMENT_PENDING.getCode()))    // 실제 status
        .putExpressionValue(":cancelled", AttributeValue.fromS(OrderStatus.CANCELLED.getCode()))
        .build();

    return table.updateItem(
        UpdateItemEnhancedRequest.builder(Order.class)
            .item(partial)
            .conditionExpression(cond)
            .returnValues(ReturnValue.ALL_NEW)
            .build());
  }

  public Key initKey(String partitionKey){
    return Key.builder().partitionValue(partitionKey).build();
  }

  private static void assertKeys(String pk) {
    if (pk == null || pk.isBlank())
      throw new IllegalArgumentException("order pk is required");
  }
}
