package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionPerformanceResponse;

public interface GetDailyPerformancePromotionApplicationServiceV1 {
  GetPromotionPerformanceResponse getPerformance(GetPromotionPerformanceRequest request);
}
