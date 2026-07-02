package com.memecommerce.payment.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmTargetPaymentRequest {
  private final String sub;
  private final String targetType;
  private final String targetId;
  private final String targetItemId;
  private final String providerCode;
  private final String paymentKey;
  private final BigDecimal amount;
  private final Long quantity;
  private final String idempotencyKey;
  private final String currency;

  @Builder
  private ConfirmTargetPaymentRequest(
      String sub,
      String targetType,
      String targetId,
      String targetItemId,
      String providerCode,
      String paymentKey,
      BigDecimal amount,
      Long quantity,
      String idempotencyKey,
      String currency) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.targetType = ValidationAssert.requireNonBlank("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.targetItemId = ValidationAssert.requireNonBlank("targetItemId", targetItemId);
    this.providerCode = ValidationAssert.requireNonBlank("providerCode", providerCode);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = ValidationAssert.requirePositive("amount", amount);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
  }

  public static ConfirmTargetPaymentRequest of(
      String sub,
      String targetType,
      String targetId,
      String targetItemId,
      String providerCode,
      String paymentKey,
      BigDecimal amount,
      Long quantity,
      String idempotencyKey,
      String currency) {
    return ConfirmTargetPaymentRequest.builder()
        .sub(sub)
        .targetType(targetType)
        .targetId(targetId)
        .targetItemId(targetItemId)
        .providerCode(providerCode)
        .paymentKey(paymentKey)
        .amount(amount)
        .quantity(quantity)
        .idempotencyKey(idempotencyKey)
        .currency(currency)
        .build();
  }
}
