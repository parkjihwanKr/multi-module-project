package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.infra.mapper.OrderQueryDdbRequestMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class OrderQueryDdbAdapterV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final OrderValidator validator;

  public OrderQueryDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String tableName, OrderValidator validator) {
    this.dynamoDbClient = OrderDdbAdapterSupport.requireDynamoDbClient(dynamoDbClient);
    this.table = OrderDdbAdapterSupport.requireTable(tableName);
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  public Optional<Order> existingOrderOpt(String targetId, String orderedSub) {
    validator.validateExistingOrder(targetId, orderedSub);

    QueryResponse response =
        dynamoDbClient.query(
            OrderQueryDdbRequestMapper.buildExistingOrderOptQuery(this.table, orderedSub, targetId));

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  public Optional<Order> findById(String id) {
    validator.validateFindById(id);

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderQueryDdbRequestMapper.buildFindByIdGetItem(this.table, id))
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(item));
  }

  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    validator.validateFindByIdempotencyKey(idempotencyKey);

    QueryResponse response =
        dynamoDbClient.query(
            OrderQueryDdbRequestMapper.buildFindByIdempotencyKeyQuery(this.table, idempotencyKey));

    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  public long countPaidByTargetIdUntil(String productId, Instant paidUntil) {
    validator.validateProductPaidUntil(productId, paidUntil);

    long count = 0L;
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryResponse response = dynamoDbClient.query(OrderQueryDdbRequestMapper.buildCountPaidByTargetIdUntilQuery(
          this.table,
          productId,
          paidUntil,
          exclusiveStartKey));
      count += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return count;
  }

  public long countPaidByTargetIdOnDate(String productId, LocalDate aggregationDate) {
    if (productId == null || productId.isBlank() || aggregationDate == null) {
      return 0L;
    }

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderQueryDdbRequestMapper.buildCountPaidByTargetIdOnDateGetItem(
                    this.table,
                    productId,
                    aggregationDate))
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

  public Optional<OrderSummary> findSummaryBySub(String sub) {
    validator.validateId(OrderDdbSchema.FIELD_SUB, sub);

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderQueryDdbRequestMapper.buildFindSummaryBySubGetItem(this.table, sub))
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(toOrderSummary(item));
  }

  public List<OrderHistorySummary> findRecentHistorySummariesBySub(String sub, int limit) {
    validator.validateId(OrderDdbSchema.FIELD_SUB, sub);

    if (limit <= 0) {
      return List.of();
    }

    List<OrderHistorySummary> histories = new ArrayList<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    do {
      QueryResponse response = dynamoDbClient.query(OrderQueryDdbRequestMapper.buildFindRecentHistorySummariesBySubQuery(
          this.table,
          sub,
          limit,
          exclusiveStartKey));
      if (response.items() != null && !response.items().isEmpty()) {
        response.items().stream()
            .map(OrderQueryDdbAdapterV1::toOrderHistorySummary)
            .limit(limit - histories.size())
            .forEach(histories::add);
      }

      exclusiveStartKey = response.lastEvaluatedKey();
    } while (histories.size() < limit && exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return List.copyOf(histories);
  }

  public PageResult<Order> findMyOrderPage(
      String orderedSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {

    validator.validatePageRequest(OrderDdbSchema.FIELD_ORDERED_SUB, orderedSub, pageRequest);

    return findFilteredOrderPage(
        OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX,
        OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB,
        OrderDdbTokens.VALUE_ORDERED_SUB,
        orderedSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> OrderQueryDdbRequestMapper.exclusiveStartKeyForMyOrder(orderedSub, cursor),
        OrderQueryDdbAdapterV1::encodeMyOrderCursor);
  }

  public PageResult<Order> findMyProductOrderPage(
      String itemOwnerSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {

    validator.validatePageRequest(OrderDdbSchema.FIELD_ITEM_OWNER_SUB, itemOwnerSub, pageRequest);

    return findFilteredOrderPage(
        OrderIndexHint.ITEM_OWNER_SUB_INDEX,
        OrderDdbExpressions.KEY_CONDITION_ITEM_OWNER_SUB,
        OrderDdbTokens.VALUE_ITEM_OWNER_SUB,
        itemOwnerSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> OrderQueryDdbRequestMapper.exclusiveStartKeyForMyProduct(itemOwnerSub, cursor),
        OrderQueryDdbAdapterV1::encodeMyProductCursor);
  }

  private PageResult<Order> findFilteredOrderPage(
      String indexName,
      String keyConditionExpression,
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest,
      Function<String, Map<String, AttributeValue>> cursorDecoder,
      Function<Map<String, AttributeValue>, String> cursorEncoder) {

    List<Map<String, AttributeValue>> visibleItems = new ArrayList<>();

    Map<String, AttributeValue> exclusiveStartKey = null;

    if (pageRequest.getCursor() != null && !pageRequest.getCursor().isBlank()) {
      exclusiveStartKey = cursorDecoder.apply(pageRequest.getCursor());
    }

    do {
      QueryResponse response = dynamoDbClient.query(OrderQueryDdbRequestMapper.buildFindFilteredOrderPageQuery(
          this.table,
          indexName,
          keyConditionExpression,
          partitionKeyToken,
          partitionValue,
          status,
          orderTypes,
          pageRequest,
          exclusiveStartKey));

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
      Function<Map<String, AttributeValue>, String> cursorEncoder) {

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

  private static String encodeMyProductCursor(Map<String, AttributeValue> attrs) {
    String id = attrs.get(OrderDdbSchema.FIELD_ID).s();

    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(id.getBytes(StandardCharsets.UTF_8));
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

  private static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
