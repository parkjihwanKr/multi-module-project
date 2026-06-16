package com.memecommerce.promotion.app.policy.apply;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;

public class ApplyPromotionPolicyImplV1 implements ApplyPromotionPolicy {

  @Override
  public void validate(PromotionStatus status, PromotionCancelReason reason) {
    if (status != PromotionStatus.DRAFT_SUBMITTED) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "요청 상태의 프로모션만 승인할 수 있습니다.");
    }
  }
}
