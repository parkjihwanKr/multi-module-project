package com.memecommerce.payment.infra.toss;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.payment.domain.converter.PaymentCancelSpec;
import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.port.PaymentProvider;
import com.memecommerce.payment.domain.port.ProviderCancelResult;
import com.memecommerce.payment.domain.port.ProviderConfirmResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TossPaymentServiceImplV1 implements PaymentProvider {
  private final TossPaymentsClient http;

  @Override
  public ProviderConfirmResult confirm(PaymentConfirmSpec spec) {
    ObjectNode resp;
    try {
      resp = http.confirm(
          spec.getPaymentKey(), spec.getOrderId(), spec.getTotalPrice().longValue());
    }catch (Exception e) {
      throw new RuntimeException("에러");
    }
    // Toss 오류 → 도메인 표준 예외/코드로 매핑
    return new ProviderConfirmResult(
        "TOSS", spec.getPaymentKey(), resp.asText());
  }

  @Override
  public ProviderCancelResult cancel(PaymentCancelSpec spec) {
    ObjectNode resp;
    try {
      resp = http.cancel(
          spec.getPaymentKey(), spec.getCancelAmount().longValue(),
          spec.getCancelReason());
    }catch (Exception e) {
      throw new RuntimeException("에러");
    }
    return new ProviderCancelResult(
        "TOSS", spec.getPaymentKey(), resp.asText());
  }
}
