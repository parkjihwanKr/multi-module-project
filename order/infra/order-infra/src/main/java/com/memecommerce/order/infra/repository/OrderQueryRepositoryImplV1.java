package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.constants.OrderIndexHint;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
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

public class OrderQueryRepositoryImplV1 implements OrderQueryRepositoryV1 {
  private final DynamoDbTable<Order> table;
  private final DynamoDbIndex<Order> orderSubProductIdIndex;

  public OrderQueryRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Order.class));
    this.orderSubProductIdIndex = table.index(OrderIndexHint.ORDERED_SUB_PRODUCT_ID_INDEX);
  }

  @Override
  public Optional<Order> existingOrderOpt(String productId, String orderedSub) {
    Objects.requireNonNull(productId, "productId");
    Objects.requireNonNull(orderedSub, "orderedSub");

    SdkIterable<Page<Order>> pages = orderSubProductIdIndex.query(q -> q
        .queryConditional(
            QueryConditional.keyEqualTo(k -> k
                .partitionValue(orderedSub)
                .sortValue(productId))));

    for (Page<Order> page : pages) {
      for (Order order : page.items()) {
        if (OrderStatus.isPaymentPending(order.getStatus()))
          return Optional.of(order);
      }
    }

    return Optional.empty();
  }

  @Override
  public Optional<Order> findById(String id) {
    return Optional.ofNullable(table.getItem(keyOf(id)));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    return Optional.ofNullable(table.getItem(keyOf(idempotencyKey)));
  }

  private Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}
