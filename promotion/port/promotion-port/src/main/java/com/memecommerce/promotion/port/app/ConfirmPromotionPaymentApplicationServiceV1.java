package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;

public interface ConfirmPromotionPaymentApplicationServiceV1 {
  PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request);
}
