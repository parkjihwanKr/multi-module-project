package com.memecommerce.payment.port.snapshot;

import com.memecommerce.payment.domain.entity.Payment;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundPaymentSnapshot {

  private final String orderId;
  private final String productId;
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
        .orderId(payment.getId())
        .productId(payment.getProductId())
        // 해당 부분이 IdempotencyKey의 역할을 함.
        .idempotencyKey(payment.getPaymentIntentId())
        .provider(payment.getProvider() == null ? null : payment.getProvider().getCode())
        // 아직은 Enum 아님, 왜냐하면 한 개밖에 없음
        .method(payment.getPaymentMethod() == null ? null : payment.getPaymentMethod())
        .paymentKey(payment.getPaymentKeyId())
        .amount(payment.getAmount() == null ? null : payment.getAmount().longValue())
        .currency(payment.getCurrency())
        .ver(payment.getVer())
        .build();
  }
}
