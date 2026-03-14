package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import java.util.Optional;

public interface PaymentCrudRepositoryV1 {
  void save(Payment payment);
  Optional<Payment> findById(String orderId);
  Optional<Payment> findByPaymentKeyId(String paymentKeyId);
  Optional<Payment> getVerById(String orderId);
}
