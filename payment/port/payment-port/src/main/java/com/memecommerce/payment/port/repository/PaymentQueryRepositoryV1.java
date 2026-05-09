package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import java.util.Optional;

public interface PaymentQueryRepositoryV1 {
  Optional<Payment> getPaymentWithVerById(String orderId);
  Optional<Payment> getByIdentityId(String orderId, String paymentIntentKey);
}
