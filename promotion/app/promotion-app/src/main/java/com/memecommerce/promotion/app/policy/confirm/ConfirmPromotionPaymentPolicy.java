package com.memecommerce.promotion.app.policy.confirm;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;

public interface ConfirmPromotionPaymentPolicy {
  void validate(Promotion before, ConfirmPromotionPaymentRequest request);
}
