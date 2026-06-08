package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;

public interface RegisterPromotionApplicationServiceV1 {
  RegisterPromotionResponse register(RegisterPromotionRequest request);
}
