package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.infra.constants.ProductDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ProductSummaryMapper {
  private ProductSummaryMapper() {}

  public static Map<String, AttributeValue> toItem(ProductSummary summary) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, ProductDdbSchema.FIELD_ID, summary.getId());
    putString(item, ProductDdbSchema.FIELD_USER_SUB, summary.getUserSub());
    putNumber(item, ProductDdbSchema.FIELD_TOTAL_COUNT, summary.getTotalCount());
    putNumber(item, ProductDdbSchema.FIELD_VIEW_COUNT, summary.getViewCount());
    putNumber(item, ProductDdbSchema.FIELD_ACTIVE_COUNT, summary.getActiveCount());
    putNumber(item, ProductDdbSchema.FIELD_ON_SALE_COUNT, summary.getOnSaleCount());
    putNumber(item, ProductDdbSchema.FIELD_COMING_SOON_COUNT, summary.getComingSoonCount());
    putNumber(item, ProductDdbSchema.FIELD_SOLD_OUT_COUNT, summary.getSoldOutCount());
    putNumber(item, ProductDdbSchema.FIELD_REVIEW_PENDING_COUNT, summary.getReviewPendingCount());
    putNumber(item, ProductDdbSchema.FIELD_REJECTED_COUNT, summary.getRejectedCount());
    putNumber(item, ProductDdbSchema.FIELD_DELETED_COUNT, summary.getDeletedCount());
    putInstant(item, ProductDdbSchema.FIELD_CREATED_AT, summary.getCreatedAt());
    putInstant(item, ProductDdbSchema.FIELD_UPDATED_AT, summary.getUpdatedAt());
    return item;
  }

  public static ProductSummary toDomain(Map<String, AttributeValue> item) {
    return ProductSummary.Builder.builder()
        .id(stringValue(item, ProductDdbSchema.FIELD_ID))
        .userSub(stringValue(item, ProductDdbSchema.FIELD_USER_SUB))
        .totalCount(intValue(item, ProductDdbSchema.FIELD_TOTAL_COUNT))
        .viewCount(longValue(item, ProductDdbSchema.FIELD_VIEW_COUNT))
        .activeCount(intValue(item, ProductDdbSchema.FIELD_ACTIVE_COUNT))
        .onSaleCount(intValue(item, ProductDdbSchema.FIELD_ON_SALE_COUNT))
        .comingSoonCount(intValue(item, ProductDdbSchema.FIELD_COMING_SOON_COUNT))
        .soldOutCount(intValue(item, ProductDdbSchema.FIELD_SOLD_OUT_COUNT))
        .reviewPendingCount(intValue(item, ProductDdbSchema.FIELD_REVIEW_PENDING_COUNT))
        .rejectedCount(intValue(item, ProductDdbSchema.FIELD_REJECTED_COUNT))
        .deletedCount(intValue(item, ProductDdbSchema.FIELD_DELETED_COUNT))
        .createdAt(instantValue(item, ProductDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, ProductDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromS(value));
  }

  private static void putNumber(Map<String, AttributeValue> item, String key, int value) {
    item.put(key, AttributeValue.fromN(Integer.toString(value)));
  }

  private static void putNumber(Map<String, AttributeValue> item, String key, Long value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromN(Long.toString(value)));
  }

  private static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value == null) return;
    item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
  }

  private static String stringValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private static int intValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return 0;
    return Integer.parseInt(value.n());
  }

  private static Long longValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return 0L;
    return Long.parseLong(value.n());
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) return null;
    return Instant.ofEpochMilli(Long.parseLong(value.n()));
  }
}
