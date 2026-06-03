package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;

public interface ApplyPromotionApplicationServiceV1 {
  PatchPromotionResponse apply(ApplyPromotionRequest request);
}
