package com.memecommerce.order.infra.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import com.memecommerce.order.infra.constants.OrderIndexHint;
import com.memecommerce.order.infra.mapper.OrderItemMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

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

    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.ORDERED_SUB_PRODUCT_ID_INDEX)
                .keyConditionExpression(
                    OrderDdbConstants.FIELD_ORDERED_SUB
                        + " = :orderedSub AND "
                        + OrderDdbConstants.FIELD_PRODUCT_ID
                        + " = :productId")
                .expressionAttributeValues(
                    Map.of(
                        ":orderedSub", AttributeValue.fromS(orderedSub),
                        ":productId", AttributeValue.fromS(productId)))
                .limit(1)
                .build());

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public Optional<Order> findById(String id) {
    validator.validDeleteOrRestore(id, null);

    Map<String, AttributeValue> item = dynamoDbClient.getItem(
        GetItemRequest.builder()
            .tableName(table)
            .key(Map.of(OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id)))
            .build())
        .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(item));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    Objects.requireNonNull(idempotencyKey, "idempotencyKey");

    QueryResponse response = dynamoDbClient.query(
        QueryRequest.builder()
            .tableName(table)
            .indexName(OrderIndexHint.IDEMPOTENCY_KEY_INDEX)
            .keyConditionExpression(OrderDdbConstants.FIELD_IDEMPOTENCY_KEY + " = :idempotencyKey")
            .expressionAttributeValues(Map.of(
                ":idempotencyKey", AttributeValue.fromS(idempotencyKey)))
            .limit(1)
            .build());

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  private Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}
