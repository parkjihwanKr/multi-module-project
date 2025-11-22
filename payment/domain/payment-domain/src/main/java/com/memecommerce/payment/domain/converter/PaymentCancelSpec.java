package com.memecommerce.payment.domain.converter;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/**
 * 결제 취소(Cancel) 입력 스펙.
 * - 부분/전체 취소 공용
 * - 멱등키로 중복 취소 방지
 */
@Getter
public final class PaymentCancelSpec {

  private final String orderId;
  private final String paymentKey;
  private final String provider;
  private final String idempotencyKey;
  private final BigDecimal cancelAmount; // > 0
  private final String cancelReason;     // 기록용

  @Builder(toBuilder = true)
  private PaymentCancelSpec(
      String orderId, String paymentKey, String provider,
      String idempotencyKey, BigDecimal cancelAmount, String cancelReason) {
    if (isBlank(paymentKey))
      throw new IllegalArgumentException("paymentKey must not be blank");
    if (isBlank(provider))
      throw new IllegalArgumentException("provider must not be blank");
    if (isBlank(idempotencyKey))
      throw new IllegalArgumentException("idempotencyKey must not be blank");
    if (cancelAmount == null || cancelAmount.signum() <= 0)
      throw new IllegalArgumentException("cancelAmount must be > 0");
    if (isBlank(cancelReason))
      throw new IllegalArgumentException("cancelReason must not be blank");

    this.orderId = orderId;
    this.paymentKey = paymentKey;
    this.provider = provider;
    this.idempotencyKey = idempotencyKey;
    this.cancelAmount = cancelAmount;
    this.cancelReason = cancelReason;
  }

  private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
