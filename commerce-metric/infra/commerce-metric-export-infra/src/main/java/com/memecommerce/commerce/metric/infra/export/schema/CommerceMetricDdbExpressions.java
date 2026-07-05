package com.memecommerce.commerce.metric.infra.export.schema;

import com.memecommerce.commerce.metric.domain.CommerceMetricType;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceMetricDdbExpressions {
  private CommerceMetricDdbExpressions() {}

  public static String updateIncrementViewCount() {
    return "SET "
        + CommerceMetricDdbTokens.NAME_TARGET_TYPE
        + " = if_not_exists("
        + CommerceMetricDdbTokens.NAME_TARGET_TYPE
        + ", "
        + CommerceMetricDdbTokens.VALUE_TARGET_TYPE
        + "), "
        + CommerceMetricDdbTokens.NAME_TARGET_ID
        + " = if_not_exists("
        + CommerceMetricDdbTokens.NAME_TARGET_ID
        + ", "
        + CommerceMetricDdbTokens.VALUE_TARGET_ID
        + "), "
        + CommerceMetricDdbTokens.NAME_CREATED_AT
        + " = if_not_exists("
        + CommerceMetricDdbTokens.NAME_CREATED_AT
        + ", "
        + CommerceMetricDdbTokens.VALUE_NOW
        + "), "
        + CommerceMetricDdbTokens.NAME_UPDATED_AT
        + " = "
        + CommerceMetricDdbTokens.VALUE_NOW
        + ", "
        + CommerceMetricDdbTokens.NAME_VIEW_COUNT
        + " = if_not_exists("
        + CommerceMetricDdbTokens.NAME_VIEW_COUNT
        + ", "
        + CommerceMetricDdbTokens.VALUE_ZERO
        + ") + "
        + CommerceMetricDdbTokens.VALUE_ONE;
  }

  public static Map<String, String> namesForIncrement() {
    return Map.of(
        CommerceMetricDdbTokens.NAME_TARGET_TYPE,
        CommerceMetricDdbSchema.FIELD_TARGET_TYPE,
        CommerceMetricDdbTokens.NAME_TARGET_ID,
        CommerceMetricDdbSchema.FIELD_TARGET_ID,
        CommerceMetricDdbTokens.NAME_VIEW_COUNT,
        CommerceMetricDdbSchema.FIELD_VIEW_COUNT,
        CommerceMetricDdbTokens.NAME_CREATED_AT,
        CommerceMetricDdbSchema.FIELD_CREATED_AT,
        CommerceMetricDdbTokens.NAME_UPDATED_AT,
        CommerceMetricDdbSchema.FIELD_UPDATED_AT);
  }

  public static Map<String, AttributeValue> valuesForIncrement(
      CommerceMetricType targetType,
      String targetId,
      Instant now) {
    return Map.of(
        CommerceMetricDdbTokens.VALUE_TARGET_TYPE,
        AttributeValue.fromS(targetType.name()),
        CommerceMetricDdbTokens.VALUE_TARGET_ID,
        AttributeValue.fromS(targetId),
        CommerceMetricDdbTokens.VALUE_ZERO,
        AttributeValue.fromN("0"),
        CommerceMetricDdbTokens.VALUE_ONE,
        AttributeValue.fromN("1"),
        CommerceMetricDdbTokens.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
  }
}