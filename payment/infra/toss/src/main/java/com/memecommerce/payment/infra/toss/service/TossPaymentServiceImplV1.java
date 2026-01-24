package com.memecommerce.payment.infra.toss.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.payment.domain.converter.PaymentCancelSpec;
import com.memecommerce.payment.domain.converter.TossPaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.port.ProviderCancelResult;
import com.memecommerce.payment.domain.port.ProviderConfirmResult;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TossPaymentServiceImplV1 implements PaymentProviderServiceV1 {
  private final TossPaymentsClient http;

  @Override
  public ProviderConfirmResult confirm(
      TossPaymentConfirmSpec spec, String orderId, BigDecimal totalPrice) {

    ObjectNode resp;
    try {
      resp = http.confirm(spec.getPaymentKey(), orderId, spec.getAmount());
    } catch (Exception e) {
      return new ProviderConfirmResult(
          PaymentProvider.TOSS.getCode(), spec.getPaymentKey(), "",
          "", "FAILED");
    }

    // Toss 응답 → ProviderConfirmResult로 변환
    return new ProviderConfirmResult(
        PaymentProvider.TOSS.getCode(),
        spec.getPaymentKey(),
        resp.get("receipt").asText(),
        resp.get("approvedAt").asText(),
        resp.get("status").asText()
    );
  }

  @Override
  public ProviderCancelResult cancel(PaymentCancelSpec spec) {
    ObjectNode resp;
    try {
      resp = http.cancel(
          spec.getPaymentKey(),
          spec.getCancelAmount().longValue(),
          spec.getCancelReason()
      );
    } catch (Exception e) {
      throw new RuntimeException("에러");
    }

    return new ProviderCancelResult("TOSS", spec.getPaymentKey(), resp.asText());
  }
}
