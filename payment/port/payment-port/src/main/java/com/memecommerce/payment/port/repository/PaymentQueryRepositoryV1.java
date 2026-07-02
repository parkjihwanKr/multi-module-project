package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import java.util.Optional;

public interface PaymentQueryRepositoryV1 {
  Optional<Payment> getPaymentWithVerById(String orderId);
  Optional<Payment> getPaymentWithVerByTarget(PaymentItemTargetType targetType, String targetId);
  Optional<Payment> getByIdentityId(String orderId, String paymentIntentKey);
}
