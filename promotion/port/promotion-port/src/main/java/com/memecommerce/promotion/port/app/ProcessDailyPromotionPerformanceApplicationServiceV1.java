package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.ProcessDailyPromotionPerformanceRequest;

public interface ProcessDailyPromotionPerformanceApplicationServiceV1 {
  void process(ProcessDailyPromotionPerformanceRequest request);
}
