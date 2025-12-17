package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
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

  private final DynamoDbTable<Order> table;

  public OrderRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Order.class));
  }

  @Override
  public void prepare(@NotNull Order order) {
    assertKeys(order.getId());
    System.out.println("[Repo] prepare id=" + order.getId());
    System.out.println("[Repo] table=" + table.tableName());
    table.putItem(
        r -> r.item(order).conditionExpression(idNotExistsExpression()));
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
  public Order updateOnCreate(@NotNull Order order) {
    try {
      assertKeys(order.getId());

      // 1) PREPARE 상태에서만 확정하도록 조건 (분산 컨테이너 안전)
      Expression condition = Expression.builder()
          .expression("attribute_exists(#id) AND #status = :prepare")
          .putExpressionName("#id", "id")
          .putExpressionName("#status", "status")
          .putExpressionValue(":prepare", AttributeValue.fromS(OrderStatus.PREPARE.getCode()))
          .build();

      System.out.println("[Repo] updateOnCreate id=" + order.getId());
      System.out.println("[Repo] table=" + table.tableName());

      // 2) ignoreNulls(true): null로 준 필드는 덮어쓰지 않음(부분 수정)
      return table.updateItem(
          UpdateItemEnhancedRequest.builder(Order.class)
              .item(order)
              .conditionExpression(condition)
              .ignoreNulls(true)
              .returnValues(ReturnValue.ALL_NEW)
              .build()
      );
    }catch (ConditionalCheckFailedException e) {
      Order cur = table.getItem(initKey(order.getId()));
      System.out.println(
          "[Repo][COND-FAIL] id=" + order.getId()
              + " exists=" + (cur != null)
              + " status=" + (cur == null ? null : cur.getStatus())
              + " idemKey=" + (cur == null ? null : cur.getIdempotencyKey())
              + " table=" + table.tableName());

      throw e;
    }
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
      String orderedNickname, String status, PageRequest pageRequest){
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
