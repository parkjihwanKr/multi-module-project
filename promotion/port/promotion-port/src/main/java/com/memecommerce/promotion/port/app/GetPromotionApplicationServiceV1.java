package com.memecommerce.promotion.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.port.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionPerformanceResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionSummaryResponse;

public interface GetPromotionApplicationServiceV1 {
  PageResult<GetPromotionSummaryResponse> getSummaryPage(
      GetPromotionSummaryPageRequest request);
  GetPromotionResponse get(String id);
  PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request);
  GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request);
  GetPromotionPerformanceResponse getPerformance(
      GetPromotionPerformanceRequest request);
}
