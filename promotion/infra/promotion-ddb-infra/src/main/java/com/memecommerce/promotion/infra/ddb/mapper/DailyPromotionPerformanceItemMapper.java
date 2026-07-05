package com.memecommerce.promotion.infra.ddb.mapper;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.ddb.schema.DailyPromotionPerformanceDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class DailyPromotionPerformanceItemMapper {
  private DailyPromotionPerformanceItemMapper() {}

  public static Map<String, AttributeValue> toItem(DailyPromotionPerformance performance) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(
        DailyPromotionPerformanceDdbSchema.FIELD_PROMOTION_ID,
        AttributeValue.fromS(performance.getPromotionId()));
    item.put(
        DailyPromotionPerformanceDdbSchema.FIELD_AGGREGATION_DATE,
        AttributeValue.fromS(performance.getAggregationDate()));
    putLong(
        item,
        DailyPromotionPerformanceDdbSchema.FIELD_CUMULATIVE_VIEW_COUNT,
        performance.getCumulativeViewCount());
    putLong(
        item,
        DailyPromotionPerformanceDdbSchema.FIELD_CUMULATIVE_ORDER_COUNT,
        performance.getCumulativeOrderCount());
    putLong(
        item,
        DailyPromotionPerformanceDdbSchema.FIELD_DAILY_VIEW_COUNT,
        performance.getDailyViewCount());
    putLong(
        item,
        DailyPromotionPerformanceDdbSchema.FIELD_DAILY_ORDER_COUNT,
        performance.getDailyOrderCount());
    item.put(
        DailyPromotionPerformanceDdbSchema.FIELD_AGGREGATED_AT,
        AttributeValue.fromN(Long.toString(performance.getAggregatedAt().toEpochMilli())));
    return item;
  }

  public static DailyPromotionPerformance toDomain(Map<String, AttributeValue> item) {
    return DailyPromotionPerformance.builder()
        .promotionId(stringValue(item, DailyPromotionPerformanceDdbSchema.FIELD_PROMOTION_ID))
        .aggregationDate(
            stringValue(item, DailyPromotionPerformanceDdbSchema.FIELD_AGGREGATION_DATE))
        .cumulativeViewCount(
            longValue(item, DailyPromotionPerformanceDdbSchema.FIELD_CUMULATIVE_VIEW_COUNT))
        .cumulativeOrderCount(
            longValue(item, DailyPromotionPerformanceDdbSchema.FIELD_CUMULATIVE_ORDER_COUNT))
        .dailyViewCount(
            longValue(item, DailyPromotionPerformanceDdbSchema.FIELD_DAILY_VIEW_COUNT))
        .dailyOrderCount(
            longValue(item, DailyPromotionPerformanceDdbSchema.FIELD_DAILY_ORDER_COUNT))
        .aggregatedAt(
            instantValue(item, DailyPromotionPerformanceDdbSchema.FIELD_AGGREGATED_AT))
        .build();
  }

  private static void putLong(Map<String, AttributeValue> item, String fieldName, Long value) {
    item.put(fieldName, AttributeValue.fromN(Long.toString(value)));
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    return item.get(fieldName).s();
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    return Long.parseLong(item.get(fieldName).n());
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String fieldName) {
    return Instant.ofEpochMilli(Long.parseLong(item.get(fieldName).n()));
  }
}
