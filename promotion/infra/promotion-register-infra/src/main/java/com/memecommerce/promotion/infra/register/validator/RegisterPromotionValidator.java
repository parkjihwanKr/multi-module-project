package com.memecommerce.promotion.infra.register.validator;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.math.BigDecimal;
import java.time.Instant;

public class RegisterPromotionValidator {
  public void validateCreate(Promotion promotion) {
    requireNonNull("promotion", promotion);
    requireNonBlank(PromotionDdbSchema.FIELD_ID, promotion.getId());
    requireNonNull(PromotionDdbSchema.FIELD_TARGET_TYPE, promotion.getTargetType());
    requireNonBlank(PromotionDdbSchema.FIELD_TARGET_ID, promotion.getTargetId());
    requireNonBlank(PromotionDdbSchema.FIELD_USER_SUB, promotion.getUserSub());
    requireNonNull(PromotionDdbSchema.FIELD_TYPE, promotion.getType());
    requireNonNull(PromotionDdbSchema.FIELD_STATUS, promotion.getStatus());
    requireNonNull(PromotionDdbSchema.FIELD_PROMOTION_FEE, promotion.getPromotionFee());
    requireNonNull(PromotionDdbSchema.FIELD_START_AT, promotion.getStartAt());
    requireNonNull(PromotionDdbSchema.FIELD_END_AT, promotion.getEndAt());
    requireNonNull(PromotionDdbSchema.FIELD_CREATED_AT, promotion.getCreatedAt());
    requireNonNull(PromotionDdbSchema.FIELD_UPDATED_AT, promotion.getUpdatedAt());
    requireNonNegative(PromotionDdbSchema.FIELD_PROMOTION_FEE, promotion.getPromotionFee());
    requireBefore(
        PromotionDdbSchema.FIELD_START_AT,
        promotion.getStartAt(),
        PromotionDdbSchema.FIELD_END_AT,
        promotion.getEndAt());
  }

  public void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  public void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new PromotionCustomException(PromotionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  public void requireNonNegative(String fieldName, BigDecimal value) {
    if (value == null || value.signum() < 0) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, fieldName);
    }
  }

  public void requireBefore(String fromFieldName, Instant from, String toFieldName, Instant to) {
    if (from == null || to == null || !from.isBefore(to)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          fromFieldName + "은 " + toFieldName + "보다 이전이어야 합니다.");
    }
  }
}
