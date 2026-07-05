package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.RegisterPromotionResponse;

public interface RegisterPromotionApplicationServiceV1 {
  RegisterPromotionResponse register(RegisterPromotionRequest request);
}
