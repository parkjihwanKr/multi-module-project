package com.memecommerce.promotion.app.policy.reject;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;

public class RejectPromotionPolicyImplV1 implements RejectPromotionPolicy {

  @Override
  public void validate(PromotionStatus status, PromotionCancelReason reason) {
    if (status != PromotionStatus.DRAFT_SUBMITTED) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "초안 제출 상태의 프로모션만 거절할 수 있습니다.");
    }
    if (reason == null)
      throw new PromotionCustomException(
          PromotionExceptionCode.REQUIRED_FIELDS, "취소 사유는 필수 입력란입니다.");
  }

}
