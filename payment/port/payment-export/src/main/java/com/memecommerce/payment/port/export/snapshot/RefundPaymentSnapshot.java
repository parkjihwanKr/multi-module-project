package com.memecommerce.payment.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundPaymentSnapshot {

  private final String orderId;
  private final String targetItemId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String provider;
  private final String method;
  private final String paymentKey;
  private final Long amount;
  private final String currency;
  private final String refundReason;
  private final Long ver;

  public static RefundPaymentSnapshot of(
      String orderId,
      String targetItemId,
      String orderedSub,
      String idempotencyKey,
      String provider,
      String method,
      String paymentKey,
      Long amount,
      String currency,
      String refundReason,
      Long ver) {
    return RefundPaymentSnapshot.builder()
        .orderId(orderId)
        .targetItemId(targetItemId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .provider(provider)
        .method(method)
        .paymentKey(paymentKey)
        .amount(amount)
        .currency(currency)
        .refundReason(refundReason)
        .ver(ver)
        .build();
  }

  public static RefundPaymentSnapshot empty() {
    return RefundPaymentSnapshot.builder().build();
  }
}
