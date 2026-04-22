package com.memecommerce.order.infra.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderQueryRepositoryImplV1 implements OrderQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ObjectMapper objectMapper;
  private final OrderValidator validator;

  public OrderQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String tableName, ObjectMapper objectMapper, OrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = tableName;
    this.objectMapper = objectMapper;
    this.validator = validator;
  }

  @Override
  public Optional<Order> existingOrderOpt(String productId, String orderedSub) {
    Objects.requireNonNull(productId, "productId");
    Objects.requireNonNull(orderedSub, "orderedSub");

    return null;
//    SdkIterable<Page<Order>> pages = orderSubProductIdIndex.query(q -> q
//        .queryConditional(
//            QueryConditional.keyEqualTo(k -> k
//                .partitionValue(orderedSub)
//                .sortValue(productId))));
//
//    for (Page<Order> page : pages) {
//      for (Order order : page.items()) {
//        if (OrderStatus.isPaymentPending(order.getStatus()))
//          return Optional.of(order);
//      }
//    }
//
//    return Optional.empty();
  }

  @Override
  public Optional<Order> findById(String id) {
    return null;
    // return Optional.ofNullable(table.getItem(keyOf(id)));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    return null;
    // return Optional.ofNullable(table.getItem(keyOf(idempotencyKey)));
  }

  private Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}
