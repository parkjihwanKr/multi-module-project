package com.memecommerce.promotion.infra.validator;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.constants.PromotionDdbSchema;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import com.memecommerce.promotion.port.usecase.query.GetPromotionListQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class PromotionValidator {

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

  public void validatePatch(PatchPromotionCommand command, Instant now){
    requireNonNull("command", command);
    requireNonBlank(PromotionDdbSchema.FIELD_ID, command.getId());
    requireNonBlank(PromotionDdbSchema.FIELD_USER_SUB, command.getSub());
    requireNonNull(PromotionDdbSchema.FIELD_UPDATED_AT, now);

    if (!hasPatchField(command)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.REQUIRED_FIELDS,
          "수정할 프로모션 필드가 필요합니다.");
    }

    if (command.getPromotionFee() != null) {
      requireNonNegative(PromotionDdbSchema.FIELD_PROMOTION_FEE, command.getPromotionFee());
    }

    if (command.getStartAt() != null && command.getEndAt() != null) {
      requireBefore(
          PromotionDdbSchema.FIELD_START_AT,
          command.getStartAt(),
          PromotionDdbSchema.FIELD_END_AT,
          command.getEndAt());
    }

  }

  public void validateRestore(SoftDeleteOrRestorePromotionCommand command, Instant now){
    requireNonNull("command", command);
    requireNonBlank(PromotionDdbSchema.FIELD_ID, command.getId());
    requireNonBlank(PromotionDdbSchema.FIELD_USER_SUB, command.getSub());
    requireNonNull(PromotionDdbSchema.FIELD_UPDATED_AT, now);
    if (!command.isFlags())
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, "flags");
  }

  public void validateSoftDelete(SoftDeleteOrRestorePromotionCommand command, Instant now){
    requireNonNull("command", command);
    requireNonBlank(PromotionDdbSchema.FIELD_ID, command.getId());
    requireNonBlank(PromotionDdbSchema.FIELD_USER_SUB, command.getSub());
    requireNonNull(PromotionDdbSchema.FIELD_UPDATED_AT, now);
    if (command.isFlags())
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, "flags");
  }

  public void validateGetById(String id) {
    requireNonBlank(PromotionDdbSchema.FIELD_ID, id);
  }

  public void validateGetList(GetPromotionListQuery query) {
    requireNonNull("query", query);
    requireNonNull(PromotionDdbSchema.FIELD_STATUS, query.getStatus());
    requireNonNull("displayAt", query.getDisplayAt());

    if (query.getSize() <= 0) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          "size는 1 이상이어야 합니다.");
    }
  }

  public void validateHardDeleteTargets(List<Promotion> promotions) {
    requireNonNull("promotions", promotions);
    for (Promotion promotion : promotions) {
      requireNonNull("promotion", promotion);
      requireNonBlank(PromotionDdbSchema.FIELD_ID, promotion.getId());
    }
  }

  public void validateSoftDeleteTargets(List<Promotion> promotions) {
    requireNonNull("promotions", promotions);
    for (Promotion promotion : promotions) {
      requireNonNull("promotion", promotion);
      requireNonBlank(PromotionDdbSchema.FIELD_ID, promotion.getId());
    }
  }

  private boolean hasPatchField(PatchPromotionCommand command) {
    return command.getStatus() != null
        || command.getPreviousStatus() != null
        || command.getTitle() != null
        || command.getDescription() != null
        || command.getPromotionFee() != null
        || command.getStartAt() != null
        || command.getEndAt() != null
        || command.getCancelReason() != null;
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
