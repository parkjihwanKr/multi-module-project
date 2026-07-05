package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.RefundPromotionResponse;

public interface RefundPromotionApplicationServiceV1 {
  RefundPromotionResponse refund(RefundPromotionRequest request);
}
