package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;

public interface ApplyPromotionApplicationServiceV1 {
  PatchPromotionResponse apply(ApplyPromotionRequest request);
}
