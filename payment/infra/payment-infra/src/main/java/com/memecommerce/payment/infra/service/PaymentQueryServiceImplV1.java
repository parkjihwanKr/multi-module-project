package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.port.repository.PaymentCrudRepositoryV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.payment.port.usecase.query.CreatePaymentQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentQueryServiceImplV1 implements PaymentQueryServiceV1 {
  private final PaymentFactory paymentFactory;
  private final PaymentCrudRepositoryV1 paymentCrudRepository;

  // 현재 Query안에는 Failed 상태의 Payment가 들어가 있음.
  @Override
  public Payment save(CreatePaymentQuery query) {
    // 1) Payment 조립
    Payment payment = paymentFactory.of(
        query.getProductId(), query.getOrderId(), query.getIdempotencyKey(),
        query.getProductQty(), query.getProvider(), query.getPrice(),
        query.getProviderPaymentKey(), query.getProviderStatus());

    // 2) Payment 저장
    paymentCrudRepository.save(payment);

    // 3) 반환
    return payment;
  }
}
