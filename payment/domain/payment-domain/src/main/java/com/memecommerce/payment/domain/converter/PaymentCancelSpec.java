package com.memecommerce.payment.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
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
    DomainAssert.requireNonBlank("paymentKey", paymentKey);
    DomainAssert.requireNonBlank("provider", provider);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("cancelReason", cancelReason);
    if (cancelAmount == null || cancelAmount.signum() <= 0)
      throw new IllegalArgumentException("cancelAmount must be > 0");

    this.orderId = orderId;
    this.paymentKey = paymentKey;
    this.provider = provider;
    this.idempotencyKey = idempotencyKey;
    this.cancelAmount = cancelAmount;
    this.cancelReason = cancelReason;
  }
}
