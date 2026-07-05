package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.ProcessDailyPromotionPerformanceRequest;

public interface ProcessDailyPromotionPerformanceApplicationServiceV1 {
  void process(ProcessDailyPromotionPerformanceRequest request);
}
