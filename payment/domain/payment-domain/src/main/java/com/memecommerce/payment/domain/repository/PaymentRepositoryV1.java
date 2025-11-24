package com.memecommerce.payment.domain.repository;

import com.memecommerce.payment.domain.entity.Payment;

public interface PaymentRepositoryV1 {
  void save(Payment payment);
}
