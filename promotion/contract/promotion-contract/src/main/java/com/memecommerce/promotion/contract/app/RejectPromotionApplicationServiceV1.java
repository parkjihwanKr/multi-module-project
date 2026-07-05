package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;

public interface RejectPromotionApplicationServiceV1 {
  PatchPromotionResponse reject(RejectPromotionRequest request);
}
