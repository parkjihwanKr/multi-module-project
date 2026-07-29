package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.Select;

public class OrderQueryRepositoryImplV1 implements OrderQueryRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final OrderValidator validator;

  public OrderQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String tableName,
      OrderValidator validator) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = OrderRepositorySupport.requireTable(tableName);
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public Optional<Order> existingOrderOpt(String targetId, String orderedSub) {
    validator.validateExistingOrder(targetId, orderedSub);

    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.ORDERED_SUB_TARGET_ID_INDEX)
                .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB_TARGET_ID)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbTokens.VALUE_ORDERED_SUB,
                        AttributeValue.fromS(orderedSub),
                        OrderDdbTokens.VALUE_TARGET_ID,
                        AttributeValue.fromS(targetId)))
                .limit(1)
                .build());

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public Optional<Order> findById(String id) {
    validator.validateFindById(id);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(item));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    validator.validateFindByIdempotencyKey(idempotencyKey);

    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.IDEMPOTENCY_KEY_INDEX)
                .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_IDEMPOTENCY_KEY)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbTokens.VALUE_IDEMPOTENCY_KEY,
                        AttributeValue.fromS(idempotencyKey)))
                .limit(1)
                .build());

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public long countPaidByTargetIdUntil(String productId, Instant paidUntil) {
    validator.validateProductPaidUntil(productId, paidUntil);

    long count = 0L;
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(OrderIndexHint.TARGET_ID_PAID_AT_INDEX)
              .keyConditionExpression("productId = :productId AND paidAt <= :paidUntil")
              .expressionAttributeValues(
                  Map.of(
                      ":productId", AttributeValue.fromS(productId),
                      ":paidUntil", AttributeValue.fromN(Long.toString(paidUntil.toEpochMilli()))))
              .select(Select.COUNT);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(request.build());
      count += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return count;
  }

  @Override
  public long countPaidByTargetIdOnDate(String productId, LocalDate aggregationDate) {
    if (productId == null || productId.isBlank() || aggregationDate == null) {
      return 0L;
    }

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(
                        OrderDdbSchema.FIELD_ID,
                        AttributeValue.fromS(
                            OrderProductDailySummary.idOf(
                                productId, aggregationDate.toString()))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return 0L;
    }

    AttributeValue paidCount = item.get(OrderDdbSchema.FIELD_PAID_COUNT);
    if (paidCount == null || paidCount.n() == null || paidCount.n().isBlank()) {
      return 0L;
    }
    return Long.parseLong(paidCount.n());
  }

  @Override
  public Optional<OrderSummary> findSummaryBySub(String sub) {
    validator.validateId("sub", sub);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(
                        OrderDdbSchema.FIELD_ID,
                        AttributeValue.fromS(OrderSummary.idOf(sub))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(toOrderSummary(item));
  }

  @Override
  public List<OrderHistorySummary> findRecentHistorySummariesBySub(String sub, int limit) {
    validator.validateId("sub", sub);

    if (limit <= 0) {
      return List.of();
    }

    List<OrderHistorySummary> histories = new ArrayList<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    do {
      QueryRequest.Builder queryBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX)
              .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB)
              .filterExpression("begins_with(" + OrderDdbTokens.NAME_ID + ", :historyPrefix)")
              .expressionAttributeNames(Map.of(
                  OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID))
              .expressionAttributeValues(Map.of(
                  OrderDdbTokens.VALUE_ORDERED_SUB, AttributeValue.fromS(sub),
                  ":historyPrefix", AttributeValue.fromS(OrderHistorySummary.ID_PREFIX)))
              .scanIndexForward(false)
              .limit(Math.max(limit * 2, 10));

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        queryBuilder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(queryBuilder.build());
      if (response.items() != null && !response.items().isEmpty()) {
        response.items().stream()
            .map(OrderQueryRepositoryImplV1::toOrderHistorySummary)
            .limit(limit - histories.size())
            .forEach(histories::add);
      }

      exclusiveStartKey = response.lastEvaluatedKey();
    } while (histories.size() < limit
        && exclusiveStartKey != null
        && !exclusiveStartKey.isEmpty());

    return List.copyOf(histories);
  }

  @Override
  public PageResult<Order> findMyOrderPage(
      String orderedSub,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest) {

    validator.validatePageRequest("orderedSub", orderedSub, pageRequest);

    return findFilteredOrderPage(
        OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX,
        OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB,
        OrderDdbTokens.VALUE_ORDERED_SUB,
        orderedSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> exclusiveStartKeyForMyOrder(orderedSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyOrderCursor);
  }

  @Override
  public PageResult<Order> findMyProductOrderPage(
      String itemOwnerSub,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest) {

    validator.validatePageRequest("itemOwnerSub", itemOwnerSub, pageRequest);

    return findFilteredOrderPage(
        OrderIndexHint.ITEM_OWNER_SUB_INDEX,
        OrderDdbExpressions.KEY_CONDITION_ITEM_OWNER_SUB,
        OrderDdbTokens.VALUE_ITEM_OWNER_SUB,
        itemOwnerSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> exclusiveStartKeyForMyProduct(itemOwnerSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyProductCursor);
  }

  private PageResult<Order> findFilteredOrderPage(
      String indexName,
      String keyConditionExpression,
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes,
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
                  buildPageFilterValues(partitionKeyToken, partitionValue, status, orderTypes))
              .expressionAttributeNames(buildPageFilterNames(status, orderTypes))
              .filterExpression(buildPageFilterExpression(status, orderTypes))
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

  private static Map<String, String> buildPageFilterNames(
      String status, List<OrderType> orderTypes) {
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID);
    names.put(OrderDdbTokens.NAME_IS_DELETED, OrderDdbSchema.FIELD_IS_DELETED);

    if (status != null && !status.isBlank()) {
      names.put(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      names.put(OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.FIELD_ORDER_TYPE);
    }

    return names;
  }

  private static Map<String, AttributeValue> buildPageFilterValues(
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes) {

    Map<String, AttributeValue> values = new HashMap<>();

    if (status != null && !status.isBlank()) {
      values.put(OrderDdbTokens.VALUE_STATUS, AttributeValue.fromS(status));
    }
    if (hasOrderTypeFilter(orderTypes)) {
      for (int i = 0; i < orderTypes.size(); i++) {
        values.put(orderTypeValueToken(i), AttributeValue.fromS(orderTypes.get(i).getCode()));
      }
    }

    values.put(OrderDdbTokens.VALUE_FALSE, AttributeValue.fromBool(false));
    values.put(":orderHistorySummaryPrefix", AttributeValue.fromS(OrderHistorySummary.ID_PREFIX));
    values.put(":orderSummaryPrefix", AttributeValue.fromS(OrderSummary.ID_PREFIX));
    values.put(partitionKeyToken, AttributeValue.fromS(partitionValue));

    return values;
  }

  private static String buildPageFilterExpression(String status, List<OrderType> orderTypes) {
    List<String> expressions = new ArrayList<>();
    expressions.add("NOT begins_with(" + OrderDdbTokens.NAME_ID + ", :orderHistorySummaryPrefix)");
    expressions.add("NOT begins_with(" + OrderDdbTokens.NAME_ID + ", :orderSummaryPrefix)");
    expressions.add("(" + OrderDdbExpressions.CONDITION_FILTER_NOT_DELETED + ")");

    if (status != null && !status.isBlank()) {
      expressions.add(OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      expressions.add(
          OrderDdbTokens.NAME_ORDER_TYPE
              + " IN ("
              + orderTypeValueTokens(orderTypes)
              + ")");
    }

    return String.join(" AND ", expressions);
  }

  private static boolean hasOrderTypeFilter(List<OrderType> orderTypes) {
    return orderTypes != null && !orderTypes.isEmpty();
  }

  private static String orderTypeValueTokens(List<OrderType> orderTypes) {
    List<String> tokens = new ArrayList<>();
    for (int i = 0; i < orderTypes.size(); i++) {
      tokens.add(orderTypeValueToken(i));
    }
    return String.join(", ", tokens);
  }

  private static String orderTypeValueToken(int index) {
    return OrderDdbTokens.VALUE_ORDER_TYPE + index;
  }

  private static String buildNotDeletedStatusFilterExpression(String status) {
    if (status != null && !status.isBlank()) {
      return OrderDdbExpressions.CONDITION_FILTER_STATUS_AND_NOT_DELETED;
    }
    return OrderDdbExpressions.CONDITION_FILTER_NOT_DELETED;
  }

  private static String encodeMyOrderCursor(Map<String, AttributeValue> attrs) {
    String createdAtEpochMillis = attrs.get(OrderDdbSchema.FIELD_CREATED_AT).n();
    String id = attrs.get(OrderDdbSchema.FIELD_ID).s();

    String raw = createdAtEpochMillis + OrderDdbSchema.CURSOR_DELIMITER + id;

    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyOrder(
      String orderedSub,
      String cursor) {

    String[] decoded = decodeCursor(cursor, 2);
    long createdAtEpochMillis = parseCursorLong(decoded[0]);
    String id = decoded[1];

    return Map.of(
        OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbSchema.FIELD_ORDERED_SUB, AttributeValue.fromS(orderedSub),
        OrderDdbSchema.FIELD_CREATED_AT,
        AttributeValue.fromN(Long.toString(createdAtEpochMillis)));
  }

  private static String encodeMyProductCursor(Map<String, AttributeValue> attrs) {
    String id = attrs.get(OrderDdbSchema.FIELD_ID).s();

    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(id.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyProduct(
      String itemOwnerSub,
      String cursor) {

    String id = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

    return Map.of(
        OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbSchema.FIELD_ITEM_OWNER_SUB, AttributeValue.fromS(itemOwnerSub));
  }

  private static String[] decodeCursor(String cursor, int expectedSize) {
    try {
      String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

      String[] tokens = decoded.split("\\Q" + OrderDdbSchema.CURSOR_DELIMITER + "\\E", -1);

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

  private static OrderSummary toOrderSummary(Map<String, AttributeValue> item) {
    return OrderSummary.builder()
        .id(stringValue(item, OrderDdbSchema.FIELD_ID))
        .userSub(stringValue(item, OrderDdbSchema.FIELD_USER_SUB))
        .totalCount(intValue(item, OrderDdbSchema.FIELD_TOTAL_COUNT))
        .prepareCount(intValue(item, OrderDdbSchema.FIELD_PREPARE_COUNT))
        .paymentPendingCount(intValue(item, OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .paidCount(intValue(item, OrderDdbSchema.FIELD_PAID_COUNT))
        .shippingCount(intValue(item, OrderDdbSchema.FIELD_SHIPPING_COUNT))
        .completedCount(intValue(item, OrderDdbSchema.FIELD_COMPLETED_COUNT))
        .rejectedCount(intValue(item, OrderDdbSchema.FIELD_REJECTED_COUNT))
        .refundingCount(intValue(item, OrderDdbSchema.FIELD_REFUNDING_COUNT))
        .cancelledCount(intValue(item, OrderDdbSchema.FIELD_CANCELLED_COUNT))
        .refundedCount(intValue(item, OrderDdbSchema.FIELD_REFUNDED_COUNT))
        .deletedCount(intValue(item, OrderDdbSchema.FIELD_DELETED_COUNT))
        .createdAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static OrderHistorySummary toOrderHistorySummary(Map<String, AttributeValue> item) {
    return OrderHistorySummary.builder()
        .id(stringValue(item, OrderDdbSchema.FIELD_ID))
        .orderedSub(stringValue(item, OrderDdbSchema.FIELD_ORDERED_SUB))
        .orderType(OrderType.from(stringValue(item, OrderDdbSchema.FIELD_ORDER_TYPE)))
        .targetId(stringValue(item, OrderDdbSchema.FIELD_TARGET_ID))
        .itemName(stringValue(item, OrderDdbSchema.FIELD_ITEM_NAME))
        .itemCoverImageKey(stringValue(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY))
        .status(OrderStatus.from(stringValue(item, OrderDdbSchema.FIELD_STATUS)))
        .totalPrice(decimalValue(item, OrderDdbSchema.FIELD_TOTAL_PRICE))
        .quantity(longValue(item, OrderDdbSchema.FIELD_QUANTITY))
        .createdAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_CREATED_AT))
        .paidAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_PAID_AT))
        .updatedAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return value == null || value.isBlank() ? null : value;
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  private static int intValue(Map<String, AttributeValue> item, String fieldName) {
    Long value = longValue(item, fieldName);
    return value == null ? 0 : Math.toIntExact(value);
  }

  private static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  private static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
