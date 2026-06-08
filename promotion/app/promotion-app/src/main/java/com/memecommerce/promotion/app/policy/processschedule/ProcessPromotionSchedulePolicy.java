package com.memecommerce.promotion.app.policy.processschedule;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.request.ProcessPromotionScheduleRequest;

public interface ProcessPromotionSchedulePolicy {
  void validate(ProcessPromotionScheduleRequest request, Promotion promotion);
}
