package com.memecommerce.payment.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

/**
 * Toss 결제 확정(Confirm) 입력 스펙.
 * - Handler/Service 경계에서 검증된 값을 전달하기 위한 불변 VO
 * - Payment 엔티티 필드 스냅샷과 1:1 매핑되도록 네이밍 맞춤
 */
@Getter
public final class TossPaymentConfirmSpec {

  private final String paymentKey;
  private final String productId;
  private final String idempotencyKey;
  private final Long amount;
  private final String currency;           // ISO-4217 ("KRW")

  @Builder(toBuilder = true)
  private TossPaymentConfirmSpec(
      String paymentKey, String productId, String idempotencyKey,
      Long amount, String currency) {
    DomainAssert.requireNonBlank("paymentKey", paymentKey);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("productId", productId);
    DomainAssert.requireNonBlank("currency", currency);
    if (amount == null || amount <= 0)
      throw new IllegalArgumentException("productPrice must be >= 1");

    this.productId = productId;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.amount = amount;
    this.currency = currency;
  }

  public static TossPaymentConfirmSpec convertToTossConfirmSpec(PaymentConfirmSpec pcs){
    return TossPaymentConfirmSpec.builder()
        .productId(pcs.getProductId())
        .amount(pcs.getTotalPrice().longValue())
        .paymentKey(pcs.getPaymentKey())
        .idempotencyKey(pcs.getIdempotencyKey())
        .currency(pcs.getCurrency())
        .build();
  }
}
