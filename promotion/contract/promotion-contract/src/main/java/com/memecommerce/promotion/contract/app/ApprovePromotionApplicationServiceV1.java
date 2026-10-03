package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.request.ApprovePromotionRequest;
import com.memecommerce.promotion.contract.usecase.request.ApproveRequesterPromotionFinalRequest;
import com.memecommerce.promotion.contract.usecase.response.ApprovePromotionFinalResponse;
import com.memecommerce.promotion.contract.usecase.response.ApproveRequesterPromotionFinalResponse;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;

public interface ApprovePromotionApplicationServiceV1 {
  PatchPromotionResponse approve(ApprovePromotionRequest request);
  ApprovePromotionFinalResponse approveFinal(ApprovePromotionFinalRequest request);
  ApproveRequesterPromotionFinalResponse approveRequesterFinal(
      ApproveRequesterPromotionFinalRequest request);
}
