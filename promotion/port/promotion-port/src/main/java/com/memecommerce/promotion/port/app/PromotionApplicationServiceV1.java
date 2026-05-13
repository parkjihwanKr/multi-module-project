package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionListRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
import com.memecommerce.promotion.port.usecase.response.GetPromotionListResponse;
import com.memecommerce.promotion.port.usecase.response.GetPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;

public interface PromotionApplicationServiceV1 {
  RegisterPromotionResponse register(RegisterPromotionRequest request);
  PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request);
  PatchPromotionResponse patch(PatchPromotionRequest request);
  PatchPromotionResponse reject(RejectPromotionRequest request);
  PatchPromotionResponse apply(ApplyPromotionRequest request);
  GetPromotionListResponse getPromotionList(GetPromotionListRequest request);
  void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request);
  GetPromotionResponse get(String id);
}
