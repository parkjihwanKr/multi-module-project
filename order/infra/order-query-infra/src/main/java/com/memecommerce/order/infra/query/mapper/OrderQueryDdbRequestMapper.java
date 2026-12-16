package com.memecommerce.order.infra.query.mapper;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderQueryDdbRequestMapper {
  private OrderQueryDdbRequestMapper() {}

  public static Map<String, AttributeValue> buildPageFilterValues(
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
    values.put(OrderDdbTokens.VALUE_ORDER_HISTORY_SUMMARY_PREFIX, AttributeValue.fromS(OrderHistorySummary.ID_PREFIX));
    values.put(OrderDdbTokens.VALUE_ORDER_SUMMARY_PREFIX, AttributeValue.fromS(OrderSummary.ID_PREFIX));
    values.put(partitionKeyToken, AttributeValue.fromS(partitionValue));

    return values;
  }

  public static boolean hasOrderTypeFilter(List<OrderType> orderTypes) {
    return orderTypes != null && !orderTypes.isEmpty();
  }

  public static String orderTypeValueToken(int index) {
    return OrderDdbTokens.VALUE_ORDER_TYPE + index;
  }

  public static Map<String, AttributeValue> exclusiveStartKeyForMyOrder(
      String orderedSub,
      String cursor) {

    String[] decoded = decodeCursor(cursor, 2);
    long createdAtEpochMillis = parseCursorLong(decoded[0]);
    String id = decoded[1];

    return Map.of(
        OrderDdbSchema.FIELD_ID,
        AttributeValue.fromS(id),
        OrderDdbSchema.FIELD_ORDERED_SUB,
        AttributeValue.fromS(orderedSub),
        OrderDdbSchema.FIELD_CREATED_AT,
        AttributeValue.fromN(Long.toString(createdAtEpochMillis)));
  }

  public static String[] decodeCursor(String cursor, int expectedSize) {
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

  public static long parseCursorLong(String value) {
    try {
      return Long.parseLong(value);
    } catch (NumberFormatException ex) {
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }

  public static Map<String, AttributeValue> exclusiveStartKeyForMyProduct(
      String itemOwnerSub,
      String cursor) {

    String id = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

    return Map.of(
        OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbSchema.FIELD_ITEM_OWNER_SUB, AttributeValue.fromS(itemOwnerSub));
  }

  public static GetItemRequest buildFindByIdGetItem(String configuredTable, String id) {
    return GetItemRequest.builder()
                    .tableName(configuredTable)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                    .build();
  }

  public static QueryRequest buildFindFilteredOrderPageQuery(
      String table,
      String indexName,
      String keyConditionExpression,
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest,
      Map<String, AttributeValue> exclusiveStartKey) {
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
    return queryBuilder.build();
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

  private static String buildPageFilterExpression(String status, List<OrderType> orderTypes) {
    List<String> expressions = new ArrayList<>();
    expressions.add(OrderDdbExpressions.FILTER_NOT_BEGINS_WITH_OPEN + OrderDdbTokens.NAME_ID + OrderDdbExpressions.CONDITION_PAGE_FILTER_EXPRESSION_3);
    expressions.add(OrderDdbExpressions.FILTER_NOT_BEGINS_WITH_OPEN + OrderDdbTokens.NAME_ID + OrderDdbExpressions.CONDITION_PAGE_FILTER_EXPRESSION_4);
    expressions.add("(" + OrderDdbExpressions.CONDITION_FILTER_NOT_DELETED + ")");

    if (status != null && !status.isBlank()) {
      expressions.add(OrderDdbTokens.NAME_STATUS + OrderDdbExpressions.OP_EQUALS + OrderDdbTokens.VALUE_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      expressions.add(
          OrderDdbTokens.NAME_ORDER_TYPE + OrderDdbExpressions.OP_IN_OPEN + orderTypeValueTokens(orderTypes) + ")");
    }

    return String.join(OrderDdbExpressions.OP_AND, expressions);
  }

  private static String orderTypeValueTokens(List<OrderType> orderTypes) {
    List<String> tokens = new ArrayList<>();
    for (int i = 0; i < orderTypes.size(); i++) {
      tokens.add(orderTypeValueToken(i));
    }
    return String.join(", ", tokens);
  }
}
