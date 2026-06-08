package com.memecommerce.promotion.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.app.ApplyPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.ConfirmPromotionPaymentApplicationServiceV1;
import com.memecommerce.promotion.port.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RejectPromotionApplicationServiceV1;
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
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionApplicationServiceImplV1 implements PromotionApplicationServiceV1 {

  private final GetPromotionApplicationServiceV1 getApplicationService;
  private final DeletePromotionApplicationServiceV1 deleteApplicationService;
  private final RegisterPromotionApplicationServiceV1 registerApplicationService;
  private final ConfirmPromotionPaymentApplicationServiceV1 confirmPaymentApplicationService;
  private final PatchPromotionApplicationServiceV1 patchApplicationService;
  private final RejectPromotionApplicationServiceV1 rejectApplicationService;
  private final RefundPromotionApplicationServiceV1 refundApplicationService;
  private final ApplyPromotionApplicationServiceV1 applyApplicationService;

  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    return registerApplicationService.register(request);
  }

  @Override
  public PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request) {
    return confirmPaymentApplicationService.confirmPayment(request);
  }

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    return patchApplicationService.patch(request);
  }

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    return rejectApplicationService.reject(request);
  }

  @Override
  public RefundPromotionResponse refund(RefundPromotionRequest request) {
    return refundApplicationService.refund(request);
  }

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    return applyApplicationService.apply(request);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request) {
    deleteApplicationService.softDeleteOrRestore(request);
  }

  @Override
  public PageResult<GetPromotionSummaryResponse> getSummaryPage(
      GetPromotionSummaryPageRequest request) {
    return getApplicationService.getSummaryPage(request);
  }

  @Override
  public GetPromotionResponse get(String id) {
    return getApplicationService.get(id);
  }

  @Override
  public PageResult<GetMyPromotionResponse> getMyPromotionPage(GetMyPromotionPageRequest request) {
    return getApplicationService.getMyPromotionPage(request);
  }

  @Override
  public GetPromotionRegistrationPeriodResponse getRegistrationPeriod(
      GetPromotionRegistrationPeriodRequest request) {
    return getApplicationService.getRegistrationPeriod(request);
  }

  @Override
  public GetPromotionPerformanceResponse getPerformance(
      GetPromotionPerformanceRequest request) {
    return getApplicationService.getPerformance(request);
  }
}
