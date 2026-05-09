package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentQueryServiceImplV1 implements PaymentQueryServiceV1 {

  private final PaymentQueryRepositoryV1 paymentQueryRepository;

  @Override
  public Payment getByIdentityId(GetPaymentQuery query) {
    return paymentQueryRepository.getByIdentityId(
        query.getOrderId(), query.getPaymentKeyId()).orElseThrow(
        ()-> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));
  }
}
