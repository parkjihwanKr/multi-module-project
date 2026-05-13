package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentTargetType;
import java.util.Optional;

public interface PaymentQueryRepositoryV1 {
  Optional<Payment> getPaymentWithVerById(String orderId);
  Optional<Payment> getPaymentWithVerByTarget(PaymentTargetType targetType, String targetId);
  Optional<Payment> getByIdentityId(String orderId, String paymentIntentKey);
}
