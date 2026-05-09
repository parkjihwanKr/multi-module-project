package com.memecommerce.promotion.app.policy;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.promotion.domain.entity.Promotion;

public interface PromotionPaymentPolicy {
  void validate(Promotion promotion, PaymentSnapshot paymentSnapshot);
}
