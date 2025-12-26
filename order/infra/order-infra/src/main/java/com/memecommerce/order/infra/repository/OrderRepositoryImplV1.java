package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import java.util.Objects;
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
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

public class OrderRepositoryImplV1 implements OrderRepositoryV1 {

  private static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";
  private static final String ORDERED_SUB_PRODUCT_ID_INDEX = "orderedSubProductIdIndex";
  private final DynamoDbTable<Order> table;

  public OrderRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Order.class));
  }

  @Override
  public Optional<Order> existingOrderOpt(String productId, String orderedSub) {
    Objects.requireNonNull(productId, "productId");
    Objects.requireNonNull(orderedSub, "orderedSub");

    DynamoDbIndex<Order> index
        = table.index(ORDERED_SUB_PRODUCT_ID_INDEX);

    SdkIterable<Page<Order>> pages = index.query(q -> q
        .queryConditional(
            QueryConditional.keyEqualTo(k -> k
                .partitionValue(orderedSub)
                .sortValue(productId))));

    for (Page<Order> page : pages) {
      for (Order order : page.items()) {
        if (OrderStatus.isPrepare(order.getStatus()))
          return Optional.of(order);
      }
    }

    return Optional.empty();
  }

  @Override
  public void prepare(@NotNull Order order) {
    assertKeys(order.getId());
    table.putItem(
        r -> r.item(order).conditionExpression(idNotExistsExpression()));
  }

  @Override
  public void prepareAndDeleteExisting(Order cur, String deleteId) {
    assertKeys(cur.getId());
    deleteById(deleteId);
    table.putItem(
        r -> r.item(cur).conditionExpression(idNotExistsExpression()));
  }

  public void deleteById(String deleteId){
    assertKeys(deleteId);
    table.deleteItem(initKey(deleteId));
  }

  @Override
  public void markDeleted(@NotNull Order order){
    assertKeys(order.getId());

    Expression condition = Expression.builder()
        .expression("#status IN (:completed, :refunded, :rejected)")
        .putExpressionName("#status", "status")
        .putExpressionValue(":completed",
            AttributeValue.builder().s(OrderStatus.COMPLETED.getCode()).build())
        .putExpressionValue(":refunded",
            AttributeValue.builder().s(OrderStatus.REFUNDED.getCode()).build())
        .putExpressionValue(":rejected",
            AttributeValue.builder().s(OrderStatus.REJECTED.getCode()).build())
        .build();

    table.updateItem(r -> r
        .item(order)
        .ignoreNulls(true)
        .conditionExpression(condition)
    );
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

  // 해당 부분 에러
  @Override
  public Order updateOnCreate(Order toUpdate) {
    Objects.requireNonNull(toUpdate, "toUpdate");
    Objects.requireNonNull(toUpdate.getId(), "toUpdate.id");

    Expression cond = Expression.builder()
        .expression("attribute_exists(#id) AND #status = :prepare")
        .putExpressionName("#id", "id")
        .putExpressionName("#status", "status")
        .putExpressionValue(":prepare", AttributeValue.fromS(OrderStatus.PREPARE.getCode()))
        .build();

    return table.updateItem(r -> r
        .item(toUpdate)
        .ignoreNulls(true)
        .conditionExpression(cond)
    );
  }

  @Override
  public Optional<Order> findById(@NotNull String id) {
    assertKeys(id);
    return Optional.ofNullable(table.getItem(initKey(id)));
  }

  @Override
  public Order markPaid(Order partial) {
    assertKeys(partial.getId());

    Expression cond = Expression.builder()
        .expression("attribute_exists(#id) AND (#status = :prepare OR #status = :cancelled)")
        .putExpressionName("#id", "id")
        .putExpressionName("#status", "status")
        .putExpressionValue(":prepare",
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()))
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

  @Override
  public Order markCancelled(@NotNull Order order) {
    assertKeys(order.getId());

    Expression condition = Expression.builder()
        .expression("#status IN (:prepare, :cancelled)")
        .putExpressionName("#status", "status")
        .putExpressionValue(":prepare",
            AttributeValue.builder().s(OrderStatus.PREPARE.getCode()).build())
        .putExpressionValue(":cancelled",
            AttributeValue.builder().s(OrderStatus.CANCELLED.getCode()).build())
        .build();

    return table.updateItem(r -> r
        .item(order)
        .conditionExpression(condition));
  }

  @Override
  public PageResult<Order> findMyOrderPage(
      String orderedSub, String status, PageRequest pageRequest){
    return null;
  }

  private static Expression idNotExistsExpression() {
    return Expression.builder()
        .expression("attribute_not_exists(#id)")
        .putExpressionName("#id", "id")
        .build();
  }

  private static Expression idExistsExpression() {
    return Expression.builder()
        .expression("attribute_exists(#id)")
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
