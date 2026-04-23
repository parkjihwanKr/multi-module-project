package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import com.memecommerce.order.infra.constants.OrderIndexHint;
import com.memecommerce.order.infra.mapper.OrderItemMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class OrderQueryRepositoryImplV1 implements OrderQueryRepositoryV1 {
  private static final String CURSOR_DELIMITER = "|";

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final OrderValidator validator;

  public OrderQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String tableName, OrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = tableName;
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

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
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

    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.IDEMPOTENCY_KEY_INDEX)
                .keyConditionExpression(
                    OrderDdbConstants.FIELD_IDEMPOTENCY_KEY + " = :idempotencyKey")
                .expressionAttributeValues(
                    Map.of(":idempotencyKey", AttributeValue.fromS(idempotencyKey)))
                .limit(1)
                .build());

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public PageResult<Order> findMyOrderPage(
      String orderedSub, String status, PageRequest pageRequest) {
    Objects.requireNonNull(orderedSub, "orderedSub");
    Objects.requireNonNull(pageRequest, "pageRequest");
    return findFilteredOrderPage(
        OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX,
        OrderDdbConstants.FIELD_ORDERED_SUB + " = :orderedSub",
        ":orderedSub",
        orderedSub,
        status,
        pageRequest,
        cursor -> exclusiveStartKeyForMyOrder(orderedSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyOrderCursor);
  }

  @Override
  public PageResult<Order> findMyProductOrderPage(
      String productOwnerSub, String status, PageRequest pageRequest) {
    Objects.requireNonNull(productOwnerSub, "productOwnerSub");
    Objects.requireNonNull(pageRequest, "pageRequest");
    return findFilteredOrderPage(
        OrderIndexHint.PRODUCT_OWNER_SUB_INDEX,
        OrderDdbConstants.FIELD_PRODUCT_OWNER_SUB + " = :productOwnerSub",
        ":productOwnerSub",
        productOwnerSub,
        status,
        pageRequest,
        cursor -> exclusiveStartKeyForMyProduct(productOwnerSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyProductCursor);
  }

  private PageResult<Order> findFilteredOrderPage(
      String indexName,
      String keyConditionExpression,
      String partitionKeyToken,
      String partitionValue,
      String status,
      PageRequest pageRequest,
      java.util.function.Function<String, Map<String, AttributeValue>> cursorDecoder,
      java.util.function.Function<Map<String, AttributeValue>, String> cursorEncoder) {
    List<Map<String, AttributeValue>> visibleItems = new ArrayList<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    if (pageRequest.getCursor() != null && !pageRequest.getCursor().isBlank()) {
      exclusiveStartKey = cursorDecoder.apply(pageRequest.getCursor());
    }

    do {
      QueryRequest.Builder queryBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(indexName)
              .keyConditionExpression(keyConditionExpression)
              .expressionAttributeValues(
                  buildStatusFilterValues(partitionKeyToken, partitionValue, status))
              .expressionAttributeNames(buildStatusFilterNames(status))
              .filterExpression(buildNotDeletedStatusFilterExpression(status))
              .scanIndexForward(false)
              .limit(pageRequest.getSize() + 1);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        queryBuilder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(queryBuilder.build());
      if (response.items() != null && !response.items().isEmpty()) {
        visibleItems.addAll(response.items());
      }

      exclusiveStartKey = response.lastEvaluatedKey();
      if (visibleItems.size() > pageRequest.getSize()) {
        break;
      }
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return extractPageResult(visibleItems, pageRequest.getSize(), cursorEncoder);
  }

  private static PageResult<Order> extractPageResult(
      List<Map<String, AttributeValue>> visibleItems,
      int size,
      java.util.function.Function<Map<String, AttributeValue>, String> cursorEncoder) {
    List<Order> orders = new ArrayList<>();

    if (visibleItems == null || visibleItems.isEmpty()) {
      return PageResult.of(orders, null);
    }

    int visibleSize = Math.min(visibleItems.size(), size);
    for (int i = 0; i < visibleSize; i++) {
      orders.add(OrderItemMapper.toDomain(visibleItems.get(i)));
    }

    String nextCursor = null;
    if (visibleItems.size() > size) {
      nextCursor = cursorEncoder.apply(visibleItems.get(size - 1));
    }

    return PageResult.of(orders, nextCursor);
  }

  private static Map<String, String> buildStatusFilterNames(String status) {
    Map<String, String> names = new HashMap<>();
    names.put("#isDeleted", OrderDdbConstants.FIELD_IS_DELETED);
    if (status != null && !status.isBlank()) {
      names.put("#status", OrderDdbConstants.FIELD_STATUS);
    }
    return names;
  }

  private static Map<String, AttributeValue> buildStatusFilterValues(
      String partitionKeyToken, String partitionValue, String status) {
    Map<String, AttributeValue> values = new HashMap<>();
    if (status != null && !status.isBlank()) {
      values.put(":status", AttributeValue.fromS(status));
    }
    values.put(":false", AttributeValue.fromBool(false));
    values.put(partitionKeyToken, AttributeValue.fromS(partitionValue));
    return values;
  }

  private static String buildNotDeletedStatusFilterExpression(String status) {
    if (status != null && !status.isBlank()) {
      return "#status = :status AND (attribute_not_exists(#isDeleted) OR #isDeleted = :false)";
    }
    return "attribute_not_exists(#isDeleted) OR #isDeleted = :false";
  }

  private static String encodeMyOrderCursor(Map<String, AttributeValue> attrs) {
    String createdAtEpochMillis = attrs.get(OrderDdbConstants.FIELD_CREATED_AT).n();
    String id = attrs.get(OrderDdbConstants.FIELD_ID).s();
    String raw = createdAtEpochMillis + CURSOR_DELIMITER + id;
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyOrder(
      String orderedSub, String cursor) {
    String[] decoded = decodeCursor(cursor, 2);
    long createdAtEpochMillis = parseCursorLong(decoded[0]);
    String id = decoded[1];

    return Map.of(
        OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbConstants.FIELD_ORDERED_SUB, AttributeValue.fromS(orderedSub),
        OrderDdbConstants.FIELD_CREATED_AT,
            AttributeValue.fromN(Long.toString(createdAtEpochMillis)));
  }

  private static String encodeMyProductCursor(Map<String, AttributeValue> attrs) {
    String id = attrs.get(OrderDdbConstants.FIELD_ID).s();
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(id.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyProduct(
      String productOwnerSub, String cursor) {
    String id = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
    return Map.of(
        OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbConstants.FIELD_PRODUCT_OWNER_SUB, AttributeValue.fromS(productOwnerSub));
  }

  private static String[] decodeCursor(String cursor, int expectedSize) {
    try {
      String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
      String[] tokens = decoded.split("\\Q" + CURSOR_DELIMITER + "\\E", -1);
      if (tokens.length != expectedSize) {
        throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
      }
      return tokens;
    } catch (IllegalArgumentException ex) {
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }

  private static long parseCursorLong(String value) {
    try {
      return Long.parseLong(value);
    } catch (NumberFormatException ex) {
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }
}
