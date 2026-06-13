package com.memecommerce.payment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.port.usecase.support.PaymentRequestSupport;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentRequest {

  private final String orderId;
  private final String sub;
  private final String idempotencyKey;
  private final PaymentProvider provider;
  private final String paymentKey;
  private final Long amount;
  private final String currency;

  @Builder
  private ConfirmOrderPaymentRequest(
      String orderId,
      String sub,
      String idempotencyKey,
      String provider,
      String paymentKey,
      Long amount,
      String currency) {
    PaymentRequestSupport.allowCurrency(currency);

    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.provider = PaymentProvider.from(provider);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = ValidationAssert.requirePositive("amount", amount);
    this.currency = ValidationAssert.requireNonBlank("currency", currency);
  }

  public String getProviderCode() {
    return provider.getCode();
  }

  public static ConfirmOrderPaymentRequest of(
      String orderId,
      String sub,
      String idempotencyKey,
      String provider,
      String paymentKey,
      Long amount,
      String currency) {

    return ConfirmOrderPaymentRequest.builder()
        .orderId(orderId)
        .sub(sub)
        .idempotencyKey(idempotencyKey)
        .provider(provider)
        .paymentKey(paymentKey)
        .amount(amount)
        .currency(currency)
        .build();
  }
}
