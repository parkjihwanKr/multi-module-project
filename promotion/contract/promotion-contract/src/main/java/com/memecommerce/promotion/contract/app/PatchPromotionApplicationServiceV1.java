package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;

public interface PatchPromotionApplicationServiceV1 {
  PatchPromotionResponse patch(PatchPromotionRequest request);
}
