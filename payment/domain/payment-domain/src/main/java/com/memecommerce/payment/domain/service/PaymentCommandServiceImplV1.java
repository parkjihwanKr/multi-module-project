package com.memecommerce.payment.domain.service;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.converter.TossPaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.domain.port.PaymentProviderServiceV1;
import com.memecommerce.payment.domain.repository.PaymentRepositoryV1;
import java.util.Locale;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandServiceImplV1 implements PaymentCommandServiceV1 {
  private final PaymentFactory paymentFactory;
  private final PaymentRepositoryV1 paymentRepository;
  private final PaymentProviderServiceV1 paymentProviderService;

  @Override
  public Payment confirmAndApply(PaymentConfirmSpec spec) {
    if(spec.getProvider().trim()
        .toUpperCase(Locale.ROOT)
        .equals(PaymentProvider.TOSS.getCode())) {
      TossPaymentConfirmSpec tossSpec
          = TossPaymentConfirmSpec.convertToTossConfirmSpec(spec);
      paymentProviderService.confirm(
          tossSpec, spec.getOrderId(), spec.getTotalPrice());
    }
    Payment payment = paymentFactory.from(spec);
    paymentRepository.save(payment);
    return payment;
  }
}
