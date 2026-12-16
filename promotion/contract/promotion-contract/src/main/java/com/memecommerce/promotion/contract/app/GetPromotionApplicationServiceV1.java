package com.memecommerce.promotion.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionMonthlyScheduleRequest;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.contract.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionMonthlyScheduleResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionSummaryResponse;

public interface GetPromotionApplicationServiceV1 {
  PageResult<GetPromotionSummaryResponse> getSummaryPage(
      GetPromotionSummaryPageRequest request);
  GetPromotionResponse get(String id);
  PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request);
  GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request);
  GetPromotionMonthlyScheduleResponse getMonthlySchedule(GetPromotionMonthlyScheduleRequest request);
}
