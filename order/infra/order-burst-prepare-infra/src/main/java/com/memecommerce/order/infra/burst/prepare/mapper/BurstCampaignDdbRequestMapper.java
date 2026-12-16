package com.memecommerce.order.infra.burst.prepare.mapper;

import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import java.time.Clock;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class BurstCampaignDdbRequestMapper {
  private BurstCampaignDdbRequestMapper() {}

  public static GetItemRequest buildGetGetItem(
      String configuredTable,
      Map<String,AttributeValue> configuredKey) {
    return GetItemRequest.builder().tableName(configuredTable).key(configuredKey).consistentRead(true).build();
  }

  public static UpdateItemRequest buildCloseUpdateItem(
      String configuredTable,
      Map<String,AttributeValue> configuredKey,
      String reason,
      Clock configuredClock) {
    return UpdateItemRequest.builder().tableName(configuredTable).key(configuredKey)
        .updateExpression(OrderDdbExpressions.UPDATE_CLOSE)
        .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_CLOSED, AttributeValue.fromS("CLOSED"),
            OrderDdbTokens.VALUE_REASON, AttributeValue.fromS(reason), OrderDdbTokens.VALUE_NOW, AttributeValue.fromN(Long.toString(configuredClock.millis())))).build();
  }

  public static UpdateItemRequest buildMarkCapacityReducedUpdateItem(
      String configuredTable,
      Map<String,AttributeValue> configuredKey,
      Clock configuredClock) {
    return UpdateItemRequest.builder().tableName(configuredTable).key(configuredKey)
        .conditionExpression(OrderDdbExpressions.CONDITION_MARK_CAPACITY_REDUCED)
        .updateExpression(OrderDdbExpressions.UPDATE_MARK_CAPACITY_REDUCED)
        .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_CLOSED, AttributeValue.fromS("CLOSED"),
            OrderDdbTokens.VALUE_YES, AttributeValue.fromBool(true), OrderDdbTokens.VALUE_NOW, AttributeValue.fromN(Long.toString(configuredClock.millis())))).build();
  }
}
