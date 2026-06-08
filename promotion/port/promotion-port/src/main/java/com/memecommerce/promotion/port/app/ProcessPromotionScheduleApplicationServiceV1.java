package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.ProcessPromotionScheduleRequest;

public interface ProcessPromotionScheduleApplicationServiceV1 {
  void process(ProcessPromotionScheduleRequest request);
}
