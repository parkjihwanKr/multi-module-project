package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

public class OrderRepositoryImplV1 implements OrderRepositoryV1 {

  private static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";
  private static final String ORDERED_SUB_PRODUCT_ID_INDEX = "orderedSubProductIdIndex";
  private static final String ORDERED_SUB_CREATED_AT_INDEX = "orderedSubCreatedAtIndex";
  private static final String PRODUCT_OWNER_SUB_INDEX = "productOwnerSubIndex";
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
    table.deleteItem(keyOf(deleteId));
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
    return Optional.ofNullable(table.getItem(keyOf(id)));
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
      String orderedSub, String status, PageRequest pageRequest) {

    Objects.requireNonNull(orderedSub, "orderedSub");
    Objects.requireNonNull(pageRequest, "pageRequest");

    int size = pageRequest.getSize();
    String cursor = pageRequest.getCursor();

    DynamoDbIndex<Order> index = table.index(ORDERED_SUB_CREATED_AT_INDEX);

    // 1) soft delete 제외 + status 필터
    Expression filter;
    Expression.Builder fb = Expression.builder()
        .putExpressionName("#isDeleted", "isDeleted")
        .putExpressionValue(":false", AttributeValue.builder().bool(false).build());

    if (status != null && !status.isBlank()) {
      fb.expression("#status = :status AND (attribute_not_exists(#isDeleted) OR #isDeleted = :false)")
          .putExpressionName("#status", "status")
          // Service 단에서 enum name()으로 정규화된 문자열이 내려온다고 가정
          .putExpressionValue(":status", AttributeValue.builder().s(status).build());
    } else {
      fb.expression("attribute_not_exists(#isDeleted) OR #isDeleted = :false");
    }

    filter = fb.build();

    // 2) 기본 query 요청 (latest desc)
    QueryEnhancedRequest.Builder q = QueryEnhancedRequest.builder()
        .queryConditional(
            QueryConditional.keyEqualTo(
                k -> k.partitionValue(orderedSub)))
        .scanIndexForward(false)          // createdAt DESC
        .limit(size + 1)                  // 다음 페이지 존재 여부 판단용으로 +1
        .filterExpression(filter);

    // 3) cursor 가 있으면, 마지막으로 본 id를 exclusiveStartKey로 사용
    if (cursor != null && !cursor.isBlank())
      q.exclusiveStartKey(exclusiveStartKey(cursor));

    SdkIterable<Page<Order>> pages = index.query(q.build());

    List<Order> items = new ArrayList<>(size);
    String nextCursor = null;

    // Enhanced client의 query는 보통 1 page로 올 거라 첫 페이지만 처리
    for (Page<Order> page : pages) {
      List<Order> orders = page.items();
      if (orders.isEmpty()) break;

      int limit = Math.min(orders.size(), size);
      for (int i = 0; i < limit; i++)
        items.add(orders.get(i));

      // size+1로 요청했기 때문에, size보다 많이 왔으면 다음 페이지가 존재
      if (orders.size() > size) {
        Order lastVisible = orders.get(size - 1);
        nextCursor = lastVisible.getId();   // 다음 호출 시 exclusiveStartKey용
      }

      // 한 번만 돌고 종료
      break;
    }
    return PageResult.of(items, nextCursor);
  }

  @Override
  public PageResult<Order> findMyProductOrderPage(
      String productOwnerSub, String status, PageRequest pageRequest) {
    Objects.requireNonNull(productOwnerSub, "productOwnerSub");
    Objects.requireNonNull(pageRequest, "pageRequest");

    int size = pageRequest.getSize();
    String cursor = pageRequest.getCursor();

    DynamoDbIndex<Order> index = table.index(PRODUCT_OWNER_SUB_INDEX);

    // 1) soft delete 제외 + status 필터
    Expression filter;
    Expression.Builder fb = Expression.builder()
        .putExpressionName("#isDeleted", "isDeleted")
        .putExpressionValue(":false", AttributeValue.builder().bool(false).build());

    if (status != null && !status.isBlank()) {
      fb.expression("#status = :status AND (attribute_not_exists(#isDeleted) OR #isDeleted = :false)")
          .putExpressionName("#status", "status")
          // Service 단에서 enum name()으로 정규화된 문자열이 내려온다고 가정
          .putExpressionValue(":status", AttributeValue.builder().s(status).build());
    } else {
      fb.expression("attribute_not_exists(#isDeleted) OR #isDeleted = :false");
    }

    filter = fb.build();

    // 2) 기본 query 요청 (latest desc)
    QueryEnhancedRequest.Builder q = QueryEnhancedRequest.builder()
        .queryConditional(
            QueryConditional.keyEqualTo(
                k -> k.partitionValue(productOwnerSub)))
        .scanIndexForward(false)          // createdAt DESC
        .limit(size + 1)                  // 다음 페이지 존재 여부 판단용으로 +1
        .filterExpression(filter);

    // 3) cursor 가 있으면, 마지막으로 본 id를 exclusiveStartKey로 사용
    if (cursor != null && !cursor.isBlank())
      q.exclusiveStartKey(exclusiveStartKey(cursor));

    SdkIterable<Page<Order>> pages = index.query(q.build());

    List<Order> items = new ArrayList<>(size);
    String nextCursor = null;

    // Enhanced client의 query는 보통 1 page로 올 거라 첫 페이지만 처리
    for (Page<Order> page : pages) {
      List<Order> orders = page.items();
      if (orders.isEmpty()) break;

      int limit = Math.min(orders.size(), size);
      for (int i = 0; i < limit; i++)
        items.add(orders.get(i));

      // size+1로 요청했기 때문에, size보다 많이 왔으면 다음 페이지가 존재
      if (orders.size() > size) {
        Order lastVisible = orders.get(size - 1);
        nextCursor = lastVisible.getId();   // 다음 호출 시 exclusiveStartKey용
      }

      // 한 번만 돌고 종료
      break;
    }
    return PageResult.of(items, nextCursor);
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

  public Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }

  private static void assertKeys(String pk) {
    if (pk == null || pk.isBlank())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
  }

  private static Map<String, AttributeValue> exclusiveStartKey(String id) {
    // orders 테이블 PK: id (String) 기준
    return Map.of("id", AttributeValue.builder().s(id).build());
  }
}
