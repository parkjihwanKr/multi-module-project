package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;

public interface PaymentRepositoryV1 {
  void save(Payment payment);
}
