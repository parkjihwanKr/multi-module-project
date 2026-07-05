package com.memecommerce.promotion.app.policy.processschedule;

import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;

public interface ProcessPromotionSchedulePolicy {
  void validate(ProcessPromotionScheduleRequest request, Promotion promotion);
}
