package com.memecommerce.order.infra.query.mapper;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

class OrderQueryDdbRequestMapperTest {
  @Test
  void filteredPageRetainsCursorAndBindsEveryDynamicStatusAndTypeToken() {
    var cursor = Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS("last-order"));
    var request = page("PAID", List.of(OrderType.PRODUCT, OrderType.EMOJI), cursor);
    assertEquals(cursor, request.exclusiveStartKey());
    assertEquals(11, request.limit());
    assertFalse(request.scanIndexForward());
    assertEquals("orders", request.tableName());
    assertEquals(AttributeValue.fromS("PAID"), request.expressionAttributeValues().get(OrderDdbTokens.VALUE_STATUS));
    assertEquals(AttributeValue.fromS("EMOJI"), request.expressionAttributeValues().get(OrderDdbTokens.VALUE_ORDER_TYPE + 1));
    assertAllTokensBound(request);
  }

  @Test
  void omittedOptionalFiltersDoNotLeaveUnusedDynamoDbBindings() {
    var request = page(null, List.of(), Map.of());
    assertFalse(request.expressionAttributeNames().containsKey(OrderDdbTokens.NAME_STATUS));
    assertFalse(request.expressionAttributeNames().containsKey(OrderDdbTokens.NAME_ORDER_TYPE));
    assertFalse(request.expressionAttributeValues().containsKey(OrderDdbTokens.VALUE_STATUS));
    assertTrue(request.exclusiveStartKey().isEmpty());
    assertAllTokensBound(request);
  }

  private static QueryRequest page(String status, List<OrderType> types, Map<String, AttributeValue> cursor) {
    return OrderQueryDdbRequestMapper.buildFindFilteredOrderPageQuery(
        "orders", OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX, OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB,
        OrderDdbTokens.VALUE_ORDERED_SUB, "buyer", status, types, PageRequest.of(10, null), cursor);
  }
  private static void assertAllTokensBound(QueryRequest request) {
    String expression = request.keyConditionExpression() + " " + request.filterExpression();
    assertEquals(placeholders(expression, '#'), request.expressionAttributeNames().keySet());
    assertEquals(placeholders(expression, ':'), request.expressionAttributeValues().keySet());
  }
  private static Set<String> placeholders(String expression, char prefix) {
    Set<String> tokens = new HashSet<>();
    var matcher = Pattern.compile(Pattern.quote(String.valueOf(prefix)) + "[A-Za-z][A-Za-z0-9_]*").matcher(expression);
    while (matcher.find()) tokens.add(matcher.group());
    return tokens;
  }
}
