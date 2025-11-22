package com.memecommerce.payment.domain.converter;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/**
 * 결제 확정(Confirm) 입력 스펙.
 * - Handler/Service 경계에서 검증된 값을 전달하기 위한 불변 VO
 * - Payment 엔티티 필드 스냅샷과 1:1 매핑되도록 네이밍 맞춤
 */
@Getter
public final class PaymentConfirmSpec {

  private final String orderId;
  private final String productId;
  private final String provider;
  private final String paymentKey;
  private final String idempotencyKey;
  private final BigDecimal productPrice;   // 단가
  private final Long productQuantity;// 수량
  private final BigDecimal totalPrice;     // = price * qty
  private final String currency;           // ISO-4217 ("KRW")

  @Builder(toBuilder = true)
  private PaymentConfirmSpec(
      String orderId, String productId, String provider, String paymentKey,
      String idempotencyKey, BigDecimal productPrice, Long productQuantity,
      BigDecimal totalPrice, String currency) {
    if (isBlank(orderId))
      throw new IllegalArgumentException("orderId must not be blank");
    if (isBlank(productId))
      throw new IllegalArgumentException("productId must not be blank");
    if (isBlank(provider))
      throw new IllegalArgumentException("provider must not be blank");
    if (isBlank(paymentKey))
      throw new IllegalArgumentException("paymentKey must not be blank");
    if (isBlank(idempotencyKey))
      throw new IllegalArgumentException("idempotencyKey must not be blank");

    if (productPrice == null || productPrice.signum() < 0)
      throw new IllegalArgumentException("productPrice must be >= 0");
    if (productQuantity == null || productQuantity < 1)
      throw new IllegalArgumentException("productQuantity must be >= 1");
    if (totalPrice == null || totalPrice.signum() < 0)
      throw new IllegalArgumentException("totalPrice must be >= 0");
    if (isBlank(currency))
      throw new IllegalArgumentException("currency must not be blank");

    if (productPrice.multiply(
        BigDecimal.valueOf(productQuantity)).compareTo(totalPrice) != 0)
      throw new IllegalArgumentException(
          "totalPrice must equal productPrice * productQuantity");

    this.orderId = orderId;
    this.productId = productId;
    this.provider = provider;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.productPrice = productPrice;
    this.productQuantity = productQuantity;
    this.totalPrice = totalPrice;
    this.currency = currency;
  }

  private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
