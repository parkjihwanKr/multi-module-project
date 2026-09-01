package com.memecommerce.promotion.infra.ddb.mapper;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PromotionItemMapper {
  private PromotionItemMapper() {}

  public static Map<String, AttributeValue> toItem(Promotion promotion) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, PromotionDdbSchema.FIELD_ID, promotion.getId());
    putString(item, PromotionDdbSchema.FIELD_TARGET_TYPE, promotion.getTargetType().getCode());
    putString(item, PromotionDdbSchema.FIELD_TARGET_ID, promotion.getTargetId());
    putString(item, PromotionDdbSchema.FIELD_TARGET_STATUS, promotion.getTargetStatus());
    putInstant(item, PromotionDdbSchema.FIELD_TARGET_SALE_START_AT, promotion.getTargetSaleStartAt());
    putInstant(item, PromotionDdbSchema.FIELD_TARGET_SALE_END_AT, promotion.getTargetSaleEndAt());
    putString(item, PromotionDdbSchema.FIELD_USER_SUB, promotion.getUserSub());
    if (promotion.getType() != null) {
      putString(item, PromotionDdbSchema.FIELD_TYPE, promotion.getType().getCode());
    }
    putStatus(item, PromotionDdbSchema.FIELD_STATUS, promotion.getStatus());
    putStatus(item, PromotionDdbSchema.FIELD_PREVIOUS_STATUS, promotion.getPreviousStatus());
    if (promotion.getCancelReason() != null) {
      putString(
          item,
          PromotionDdbSchema.FIELD_CANCEL_REASON,
          promotion.getCancelReason().getCode());
    }
    putString(item, PromotionDdbSchema.FIELD_TITLE, promotion.getTitle());
    putString(item, PromotionDdbSchema.FIELD_DESCRIPTION, promotion.getDescription());
    if (promotion.getPromotionFee() != null) {
      item.put(
          PromotionDdbSchema.FIELD_PROMOTION_FEE,
          AttributeValue.builder().n(promotion.getPromotionFee().toPlainString()).build());
    }
    putLong(
        item,
        PromotionDdbSchema.FIELD_BEFORE_PROMOTION_VIEW_COUNT,
        promotion.getBeforePromotionViewCount());
    putLong(
        item,
        PromotionDdbSchema.FIELD_BEFORE_PROMOTION_ORDER_COUNT,
        promotion.getBeforePromotionOrderCount());
    putLong(
        item,
        PromotionDdbSchema.FIELD_AFTER_PROMOTION_VIEW_COUNT,
        promotion.getAfterPromotionViewCount());
    putLong(
        item,
        PromotionDdbSchema.FIELD_AFTER_PROMOTION_ORDER_COUNT,
        promotion.getAfterPromotionOrderCount());
    putInstant(item, PromotionDdbSchema.FIELD_PERFORMANCE_STARTED_AT, promotion.getPerformanceStartedAt());
    putInstant(item, PromotionDdbSchema.FIELD_PERFORMANCE_ENDED_AT, promotion.getPerformanceEndedAt());
    putInstant(item, PromotionDdbSchema.FIELD_START_AT, promotion.getStartAt());
    putInstant(item, PromotionDdbSchema.FIELD_END_AT, promotion.getEndAt());
    putInstant(item, PromotionDdbSchema.FIELD_CREATED_AT, promotion.getCreatedAt());
    putInstant(item, PromotionDdbSchema.FIELD_UPDATED_AT, promotion.getUpdatedAt());
    putInstant(item, PromotionDdbSchema.FIELD_DELETED_AT, promotion.getDeletedAt());
    return item;
  }

  public static Promotion toDomain(Map<String, AttributeValue> item) {
    return Promotion.builder()
        .id(stringValue(item, PromotionDdbSchema.FIELD_ID))
        .targetType(targetTypeValue(item))
        .targetId(targetIdValue(item))
        .targetStatus(stringValue(item, PromotionDdbSchema.FIELD_TARGET_STATUS))
        .targetSaleStartAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_TARGET_SALE_START_AT))
        .targetSaleEndAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_TARGET_SALE_END_AT))
        .userSub(stringValue(item, PromotionDdbSchema.FIELD_USER_SUB))
        .type(typeValue(item, PromotionDdbSchema.FIELD_TYPE))
        .status(statusValue(item, PromotionDdbSchema.FIELD_STATUS))
        .previousStatus(statusValue(item, PromotionDdbSchema.FIELD_PREVIOUS_STATUS))
        .cancelReason(cancelReasonValue(item, PromotionDdbSchema.FIELD_CANCEL_REASON))
        .title(stringValue(item, PromotionDdbSchema.FIELD_TITLE))
        .description(stringValue(item, PromotionDdbSchema.FIELD_DESCRIPTION))
        .promotionFee(decimalValue(item, PromotionDdbSchema.FIELD_PROMOTION_FEE))
        .beforePromotionViewCount(longValue(item, PromotionDdbSchema.FIELD_BEFORE_PROMOTION_VIEW_COUNT))
        .beforePromotionOrderCount(longValue(item, PromotionDdbSchema.FIELD_BEFORE_PROMOTION_ORDER_COUNT))
        .afterPromotionViewCount(longValue(item, PromotionDdbSchema.FIELD_AFTER_PROMOTION_VIEW_COUNT))
        .afterPromotionOrderCount(longValue(item, PromotionDdbSchema.FIELD_AFTER_PROMOTION_ORDER_COUNT))
        .performanceStartedAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_PERFORMANCE_STARTED_AT))
        .performanceEndedAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_PERFORMANCE_ENDED_AT))
        .startAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_START_AT))
        .endAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_END_AT))
        .createdAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_UPDATED_AT))
        .deletedAt(instantEpochMillisValue(item, PromotionDdbSchema.FIELD_DELETED_AT))
        .build();
  }

  public static AttributeValue stringAttr(String value) {
    if (value == null) {
      return null;
    }
    return AttributeValue.builder().s(value).build();
  }

  public static AttributeValue statusAttr(PromotionStatus value) {
    if (value == null) {
      return null;
    }
    return stringAttr(value.getCode());
  }

  public static AttributeValue decimalAttr(BigDecimal value) {
    if (value == null) {
      return null;
    }
    return AttributeValue.builder().n(value.toPlainString()).build();
  }

  public static AttributeValue instantEpochMillisAttr(Instant value) {
    if (value == null) {
      return null;
    }
    return AttributeValue.builder().n(Long.toString(value.toEpochMilli())).build();
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value != null) {
      item.put(key, stringAttr(value));
    }
  }

  private static void putStatus(Map<String, AttributeValue> item, String key, PromotionStatus value) {
    if (value != null) {
      item.put(key, statusAttr(value));
    }
  }

  private static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value != null) {
      item.put(key, instantEpochMillisAttr(value));
    }
  }

  private static void putLong(Map<String, AttributeValue> item, String key, Long value) {
    if (value != null) {
      item.put(key, AttributeValue.builder().n(Long.toString(value)).build());
    }
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return (value == null || value.isBlank()) ? null : value;
  }

  private static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  private static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Instant.ofEpochMilli(Long.parseLong(attributeValue.n()));
  }

  private static PromotionCancelReason cancelReasonValue(
      Map<String, AttributeValue> item,
      String fieldName
  ) {
    return PromotionCancelReason.from(stringValue(item, fieldName));
  }

  private static PromotionStatus statusValue(
      Map<String, AttributeValue> item,
      String fieldName
  ) {
    String value = stringValue(item, fieldName);
    return value == null ? null : PromotionStatus.from(value);
  }

  private static PromotionType typeValue(
      Map<String, AttributeValue> item,
      String fieldName
  ) {
    String value = stringValue(item, fieldName);
    return value == null ? null : PromotionType.from(value);
  }

  private static PromotionTargetType targetTypeValue(Map<String, AttributeValue> item) {
    String value = stringValue(item, PromotionDdbSchema.FIELD_TARGET_TYPE);
    return value == null ? PromotionTargetType.PRODUCT : PromotionTargetType.from(value);
  }

  private static String targetIdValue(Map<String, AttributeValue> item) {
    return stringValue(item, PromotionDdbSchema.FIELD_TARGET_ID);
  }
}
