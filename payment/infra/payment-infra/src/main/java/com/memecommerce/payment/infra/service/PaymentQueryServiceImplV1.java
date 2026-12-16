package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.infra.repository.PaymentQueryDdbAdapterV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PaymentQueryServiceImplV1 implements PaymentQueryServiceV1 {
  private final PaymentQueryDdbAdapterV1 adapter;

  @Override
  public Optional<Payment> getPaymentWithVerById(String orderId) {
    return adapter.getPaymentWithVerById(orderId);
  }
  @Override
  public Optional<Payment> getPaymentWithVerByTarget(PaymentItemTargetType targetType, String targetId) {
    return adapter.getPaymentWithVerByTarget(targetType, targetId);
  }
  @Override
  public Optional<Payment> getByIdentityId(String orderId, String paymentIntentKey) {
    return adapter.getByIdentityId(orderId, paymentIntentKey);
  }
}
