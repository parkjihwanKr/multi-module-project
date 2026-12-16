package com.memecommerce.order.infra.query.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.infra.query.mapper.OrderQueryDdbRequestMapper;
import com.memecommerce.order.infra.query.validator.OrderQueryValidator;
import java.nio.charset.StandardCharsets;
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
  private final OrderQueryValidator validator;

  public OrderQueryDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String tableName, OrderQueryValidator validator) {
    this.dynamoDbClient = OrderDdbAdapterSupport.requireDynamoDbClient(dynamoDbClient);
    this.table = OrderDdbAdapterSupport.requireTable(tableName);
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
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

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }
}
