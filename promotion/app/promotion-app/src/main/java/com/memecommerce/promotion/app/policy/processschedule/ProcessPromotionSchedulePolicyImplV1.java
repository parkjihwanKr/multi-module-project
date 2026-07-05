package com.memecommerce.promotion.app.policy.processschedule;

import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;

public class ProcessPromotionSchedulePolicyImplV1 implements ProcessPromotionSchedulePolicy{

  @Override
  public void validate(ProcessPromotionScheduleRequest request, Promotion promotion) {
    if (promotion.getTargetType().getCode().equals(request.getTargetType())
        || !promotion.getTargetId().equals(request.getTargetId()))
      throw new PromotionCustomException(PromotionExceptionCode.NOT_MATCH_PROMOTION);
  }
}
