package com.memecommerce.promotion.app.policy.apply;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;

public class ApprovePromotionPolicyImplV1 implements ApprovePromotionPolicy {

  @Override
  public void validate(PromotionStatus status, PromotionCancelReason reason) {
    if (status != PromotionStatus.DRAFT_SUBMITTED) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "초안 제출 상태의 프로모션만 승인할 수 있습니다.");
    }
  }

  @Override
  public void validateFinal(String sub, String role, PromotionStatus status) {
    if (status != PromotionStatus.REQUESTER_APPROVED)
      throw new PromotionCustomException(
          PromotionExceptionCode.CAN_NOT_UPDATE, "현재 프로모션 진행 상황에서 전이될 수 없는 상태입니다.");
    if (!"ROLE_ADMIN".equals(role) && !"ADMIN".equals(role))
      throw new PromotionCustomException(PromotionExceptionCode.UNAUTHORIZED);
  }
}
