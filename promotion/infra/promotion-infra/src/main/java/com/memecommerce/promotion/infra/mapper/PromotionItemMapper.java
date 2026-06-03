package com.memecommerce.promotion.infra.mapper;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.constants.PromotionDdbConstants;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PromotionItemMapper {
  private PromotionItemMapper() {}

  public static Map<String, AttributeValue> toItem(Promotion promotion) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, PromotionDdbConstants.FIELD_ID, promotion.getId());
    putString(item, PromotionDdbConstants.FIELD_PRODUCT_ID, promotion.getProductId());
    putString(item, PromotionDdbConstants.FIELD_USER_SUB, promotion.getUserSub());
    if (promotion.getType() != null) {
      putString(item, PromotionDdbConstants.FIELD_TYPE, promotion.getType().getCode());
    }
    putStatus(item, PromotionDdbConstants.FIELD_STATUS, promotion.getStatus());
    putStatus(item, PromotionDdbConstants.FIELD_PREVIOUS_STATUS, promotion.getPreviousStatus());
    if (promotion.getCancelReason() != null) {
      putString(
          item,
          PromotionDdbConstants.FIELD_CANCEL_REASON,
          promotion.getCancelReason().getCode());
    }
    putString(item, PromotionDdbConstants.FIELD_TITLE, promotion.getTitle());
    putString(item, PromotionDdbConstants.FIELD_DESCRIPTION, promotion.getDescription());
    if (promotion.getPromotionFee() != null) {
      item.put(
          PromotionDdbConstants.FIELD_PROMOTION_FEE,
          AttributeValue.builder().n(promotion.getPromotionFee().toPlainString()).build());
    }
    putInstant(item, PromotionDdbConstants.FIELD_START_AT, promotion.getStartAt());
    putInstant(item, PromotionDdbConstants.FIELD_END_AT, promotion.getEndAt());
    putInstant(item, PromotionDdbConstants.FIELD_CREATED_AT, promotion.getCreatedAt());
    putInstant(item, PromotionDdbConstants.FIELD_UPDATED_AT, promotion.getUpdatedAt());
    putInstant(item, PromotionDdbConstants.FIELD_DELETED_AT, promotion.getDeletedAt());
    return item;
  }

  public static Promotion toDomain(Map<String, AttributeValue> item) {
    return Promotion.builder()
        .id(stringValue(item, PromotionDdbConstants.FIELD_ID))
        .productId(stringValue(item, PromotionDdbConstants.FIELD_PRODUCT_ID))
        .userSub(stringValue(item, PromotionDdbConstants.FIELD_USER_SUB))
        .type(typeValue(item, PromotionDdbConstants.FIELD_TYPE))
        .status(statusValue(item, PromotionDdbConstants.FIELD_STATUS))
        .previousStatus(statusValue(item, PromotionDdbConstants.FIELD_PREVIOUS_STATUS))
        .cancelReason(cancelReasonValue(item, PromotionDdbConstants.FIELD_CANCEL_REASON))
        .title(stringValue(item, PromotionDdbConstants.FIELD_TITLE))
        .description(stringValue(item, PromotionDdbConstants.FIELD_DESCRIPTION))
        .promotionFee(decimalValue(item, PromotionDdbConstants.FIELD_PROMOTION_FEE))
        .startAt(instantEpochMillisValue(item, PromotionDdbConstants.FIELD_START_AT))
        .endAt(instantEpochMillisValue(item, PromotionDdbConstants.FIELD_END_AT))
        .createdAt(instantEpochMillisValue(item, PromotionDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(item, PromotionDdbConstants.FIELD_UPDATED_AT))
        .deletedAt(instantEpochMillisValue(item, PromotionDdbConstants.FIELD_DELETED_AT))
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
}
