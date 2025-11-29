package com.memecommerce.infra.order.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.repository.OrderRepositoryV1;
import java.util.Iterator;
import java.util.Optional;
import software.amazon.awssdk.annotations.NotNull;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

public class OrderRepositoryImplV1 implements OrderRepositoryV1 {

  private static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";

  private final DynamoDbTable<Order> table;

  public OrderRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Order.class));
  }

  @Override
  public void prepare(@NotNull Order order) {
    assertKeys(order.getId());
    table.putItem(r -> r.item(order).conditionExpression(idNotExistsExpression()));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String key) {
    DynamoDbIndex<Order> index = table.index(IDEMPOTENCY_KEY_INDEX);

    SdkIterable<Page<Order>> pages
        = index.query(q -> q.queryConditional(
            QueryConditional.keyEqualTo(k -> k.partitionValue(key))));

    for (Page<Order> page : pages) {
      for (Order order : page.items()) {
        return Optional.of(order);
      }
    }

    return Optional.empty();
  }

  @Override
  public void updateOnCreate(@NotNull Order order) {
    assertKeys(order.getId());
    table.putItem(r -> r.item(order).conditionExpression(idNotExistsExpression()));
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
        .putExpressionValue(":pending",
            AttributeValue.fromS(OrderStatus.PAYMENT_PENDING.getCode()))
        .putExpressionValue(":cancelled",
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode()))
        .build();

    return table.updateItem(
        UpdateItemEnhancedRequest.builder(Order.class)
            .item(partial)
            .conditionExpression(cond)
            .returnValues(ReturnValue.ALL_NEW)
            .build());
  }

  private static Expression idNotExistsExpression() {
    return Expression.builder()
        .expression("attribute_not_exists(#id)")
        .putExpressionName("#id", "id")
        .build();
  }

  public Key initKey(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }

  private static void assertKeys(String pk) {
    if (pk == null || pk.isBlank()) {
      throw new IllegalArgumentException("order pk is required");
    }
  }
}
