package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.RefundPromotionResponse;

public interface RefundPromotionApplicationServiceV1 {
  RefundPromotionResponse refund(RefundPromotionRequest request);
}
