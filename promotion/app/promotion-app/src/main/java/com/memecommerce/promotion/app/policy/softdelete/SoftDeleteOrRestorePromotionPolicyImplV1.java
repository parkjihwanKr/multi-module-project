package com.memecommerce.promotion.app.policy.softdelete;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;

public class SoftDeleteOrRestorePromotionPolicyImplV1 implements
    SoftDeleteOrRestorePromotionPolicy {

  @Override
  public void validate(Promotion before, boolean isFlags) {
    if (before == null) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);
    }

    if (isFlags) {
      validateRestore(before);
      return;
    }

    validateSoftDelete(before);
  }

  private void validateSoftDelete(Promotion before) {
    // 1) 이미 삭제된 프로모션은 soft delete 할 수 없다.
    if (before.getDeletedAt() != null) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          "이미 삭제된 프로모션입니다.");
    }

    // 2) 완료성 상태의 프로모션만 soft delete 할 수 있다.
    if (!PromotionStatus.isAvailableSoftDelete(before.getStatus())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          "종료, 거절, 삭제 상태의 프로모션만 삭제할 수 있습니다.");
    }
  }

  private void validateRestore(Promotion before) {
    // 1) 삭제되지 않은 프로모션은 restore 할 수 없다.
    if (before.getDeletedAt() == null) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          "삭제되지 않은 프로모션은 복원할 수 없습니다.");
    }

    // 2) soft delete 가능한 상태로 삭제된 프로모션만 restore 할 수 있다.
    if (!PromotionStatus.isAvailableSoftDelete(before.getStatus())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          "삭제 가능한 상태로 삭제된 프로모션만 복원할 수 있습니다.");
    }
  }
}
