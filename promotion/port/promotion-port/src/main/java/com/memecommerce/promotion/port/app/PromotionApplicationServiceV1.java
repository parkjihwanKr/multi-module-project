package com.memecommerce.promotion.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionRegistrationPeriodRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
import com.memecommerce.promotion.port.usecase.response.GetMyPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionPerformanceResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionRegistrationPeriodResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionSummaryResponse;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RefundPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;

public interface PromotionApplicationServiceV1 {
  RegisterPromotionResponse register(RegisterPromotionRequest request);
  PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request);
  PatchPromotionResponse patch(PatchPromotionRequest request);
  PatchPromotionResponse reject(RejectPromotionRequest request);
  RefundPromotionResponse refund(RefundPromotionRequest request);
  PatchPromotionResponse apply(ApplyPromotionRequest request);
  PageResult<GetPromotionSummaryResponse> getSummaryPage(
      GetPromotionSummaryPageRequest request);
  void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request);
  GetPromotionResponse get(String id);
  PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request);
  GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request);
  GetPromotionPerformanceResponse getPerformance(GetPromotionPerformanceRequest request);
}
