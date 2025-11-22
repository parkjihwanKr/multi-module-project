package com.memecommerce.payment.domain.service;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.domain.repository.PaymentRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentServiceImplV1 implements PaymentCommandServiceV1 {
  private final PaymentFactory paymentFactory;
  private final PaymentRepositoryV1 paymentRepository;

  @Override
  public Payment confirmAndApply(PaymentConfirmSpec spec) {
    return null;
  }
}
