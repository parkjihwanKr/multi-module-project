package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;

public interface PatchPromotionApplicationServiceV1 {
  PatchPromotionResponse patch(PatchPromotionRequest request);
}
