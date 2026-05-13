package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmPromotionPaymentRequest {
  private final String sub;
  private final String id;
  private final String paymentKey;
  private final Long amount;
  private final String idempotencyKey;
  private final String currency;

  @Builder
  private ConfirmPromotionPaymentRequest(
      String sub,
      String id,
      String paymentKey,
      Long amount,
      String idempotencyKey,
      String currency) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = ValidationAssert.requireNonNull("amount", amount);
    this.idempotencyKey =
        ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
  }

  public static ConfirmPromotionPaymentRequest of(
      String sub,
      String id,
      String paymentKey,
      Long amount,
      String idempotencyKey,
      String currency) {
    return ConfirmPromotionPaymentRequest.builder()
        .sub(sub)
        .id(id)
        .paymentKey(paymentKey)
        .amount(amount)
        .idempotencyKey(idempotencyKey)
        .currency(currency)
        .build();
  }
}
