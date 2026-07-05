package com.memecommerce.promotion.infra.validator;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class PromotionValidator {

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
