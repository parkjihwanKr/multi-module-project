package com.memecommerce.promotion.infra.mapper;

import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PromotionSummaryMapper {
  private PromotionSummaryMapper() {}

  public static PromotionSummary toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      return null;
    }

    return PromotionSummary.Builder.builder()
        .id(stringValue(item, PromotionDdbSchema.FIELD_ID))
        .userSub(stringValue(item, PromotionDdbSchema.FIELD_USER_SUB))
        .totalCount(intValue(item, PromotionDdbSchema.FIELD_TOTAL_COUNT))
        .viewCount(longValue(item, PromotionDdbSchema.FIELD_VIEW_COUNT))
        .paymentPendingCount(intValue(item, PromotionDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .draftSubmittedCount(
            intValue(item, PromotionDdbSchema.FIELD_DRAFT_SUBMITTED_COUNT, "requestedCount"))
        .scheduledCount(intValue(item, PromotionDdbSchema.FIELD_SCHEDULED_COUNT))
        .inProgressCount(
            intValue(item, PromotionDdbSchema.FIELD_IN_PROGRESS_COUNT, "activeCount"))
        .endedCount(intValue(item, PromotionDdbSchema.FIELD_ENDED_COUNT))
        .draftRejectedCount(
            intValue(item, PromotionDdbSchema.FIELD_DRAFT_REJECTED_COUNT, "rejectedCount"))
        .deletedCount(intValue(item, PromotionDdbSchema.FIELD_DELETED_COUNT))
        .createdAt(instantValue(item, PromotionDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, PromotionDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }
    return value.s();
  }

  private static Integer intValue(Map<String, AttributeValue> item, String fieldName) {
    return intValue(item, fieldName, null);
  }

  private static Integer intValue(
      Map<String, AttributeValue> item,
      String fieldName,
      String legacyFieldName) {
    Long value = longValue(item, fieldName);
    if (value == null && legacyFieldName != null) {
      value = longValue(item, legacyFieldName);
    }
    return value == null ? 0 : Math.toIntExact(value);
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String fieldName) {
    Long value = longValue(item, fieldName);
    return value == null ? null : Instant.ofEpochMilli(value);
  }
}
