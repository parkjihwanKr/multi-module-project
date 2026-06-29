package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmMemeEmojiPaymentRequest {
  private final String sub;
  private final String id;
  private final String orderId;
  private final String paymentKey;
  private final Long amount;
  private final String idempotencyKey;
  private final String currency;

  @Builder
  private ConfirmMemeEmojiPaymentRequest(
      String sub,
      String id,
      String orderId,
      String paymentKey,
      Long amount,
      String idempotencyKey,
      String currency) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = ValidationAssert.requireNonNull("amount", amount);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
  }

  public static ConfirmMemeEmojiPaymentRequest of(
      String sub,
      String id,
      String orderId,
      String paymentKey,
      Long amount,
      String idempotencyKey,
      String currency) {
    return ConfirmMemeEmojiPaymentRequest.builder()
        .sub(sub)
        .id(id)
        .orderId(orderId)
        .paymentKey(paymentKey)
        .amount(amount)
        .idempotencyKey(idempotencyKey)
        .currency(currency)
        .build();
  }
}
