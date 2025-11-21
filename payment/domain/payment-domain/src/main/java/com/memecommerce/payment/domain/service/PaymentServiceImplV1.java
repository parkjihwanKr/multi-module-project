package com.memecommerce.payment.domain.service;

import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.domain.repository.PaymentRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentServiceImplV1 implements PaymentServiceV1{
  private final PaymentFactory paymentFactory;
  private final PaymentRepositoryV1 paymentRepository;
}
