package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;

public interface ProcessPromotionScheduleApplicationServiceV1 {
  void process(ProcessPromotionScheduleRequest request);
}
