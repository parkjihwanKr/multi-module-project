package com.memecommerce.payment.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.contract.usecase.support.PaymentRequestSupport;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentRequest {

  private final String orderId;
  private final String sub;
  private final String idempotencyKey;
  private final String provider;
  private final String paymentKey;
  private final String currency;

  @Builder
  private ConfirmOrderPaymentRequest(
      String orderId,
      String sub,
      String idempotencyKey,
      String provider,
      String paymentKey,
      String currency) {
    String normalizedCurrency = currency == null || currency.isBlank() ? "KRW" : currency;
    PaymentRequestSupport.allowCurrency(normalizedCurrency);

    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.provider = ValidationAssert.requireNonBlank("provider", provider);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.currency = normalizedCurrency;
  }

  public static ConfirmOrderPaymentRequest of(
      String orderId,
      String sub,
      String idempotencyKey,
      String provider,
      String paymentKey,
      String currency) {

    return ConfirmOrderPaymentRequest.builder()
        .orderId(orderId)
        .sub(sub)
        .idempotencyKey(idempotencyKey)
        .provider(provider)
        .paymentKey(paymentKey)
        .currency(currency)
        .build();
  }
}
