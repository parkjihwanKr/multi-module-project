package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.repository.OrderCrudRepositoryV1;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

public class OrderCrudRepositoryImplV1 implements OrderCrudRepositoryV1 {
  private static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";
  private static final String ORDERED_SUB_PRODUCT_ID_INDEX = "orderedSubProductIdIndex";
  private static final String ORDERED_SUB_CREATED_AT_INDEX = "orderedSubCreatedAtIndex";
  private static final String PRODUCT_OWNER_SUB_INDEX = "productOwnerSubIndex";
  private final DynamoDbTable<Order> table;

  public OrderCrudRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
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
  public Optional<Order> findById(String id) {
    return Optional.ofNullable(table.getItem(keyOf(id)));
  }

  private Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}
