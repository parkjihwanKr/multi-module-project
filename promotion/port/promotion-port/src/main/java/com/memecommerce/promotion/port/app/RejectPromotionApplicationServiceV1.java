package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;

public interface RejectPromotionApplicationServiceV1 {
  PatchPromotionResponse reject(RejectPromotionRequest request);
}
