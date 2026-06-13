package com.memecommerce.payment.port.snapshot;

import com.memecommerce.payment.domain.entity.Payment;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundPaymentSnapshot {

  private final String orderId;
  private final String itemTargetId;
  private final String idempotencyKey;
  private final String provider;
  private final String method;
  private final String paymentKey;
  private final Long amount;
  private final String currency;
  private final Long ver;

  public static RefundPaymentSnapshot of() {
    return RefundPaymentSnapshot.builder().build();
  }

  public static RefundPaymentSnapshot from(Payment payment) {
    if (payment == null) return RefundPaymentSnapshot.of();

    return RefundPaymentSnapshot.builder()
        .orderId(payment.getTargetId())
        .itemTargetId(payment.getItemTargetId())
        // ?????봔?브쑴??IdempotencyKey????釉????
        .idempotencyKey(payment.getPaymentIntentId())
        .provider(payment.getProvider() == null ? null : payment.getProvider().getCode())
        // ?袁⑹춦?? Enum ?袁⑤뻷, ??뺢튂??롢늺 ??揶쏆뮆而????곸벉
        .method(payment.getPaymentMethod() == null ? null : payment.getPaymentMethod())
        .paymentKey(payment.getPaymentKeyId())
        .amount(payment.getAmount() == null ? null : payment.getAmount().longValue())
        .currency(payment.getCurrency())
        .ver(payment.getVer())
        .build();
  }
}
