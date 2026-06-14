package com.memecommerce.payment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.support.PaymentAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmTargetPaymentRequest {
  private final String targetType;
  private final String targetId;
  private final String itemTargetId;
  private final String providerCode;
  private final String paymentKey;
  private final BigDecimal amount;
  private final Long quantity;
  private final String idempotencyKey;
  private final String currency;

  @Builder
  private ConfirmTargetPaymentRequest(
      String targetType,
      String targetId,
      String itemTargetId,
      String providerCode,
      String paymentKey,
      BigDecimal amount,
      Long quantity,
      String idempotencyKey,
      String currency) {
    this.targetType = ValidationAssert.requireNonBlank("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.itemTargetId = ValidationAssert.requireNonBlank("itemTargetId", itemTargetId);
    this.providerCode = PaymentAssert.requireProvider("providerCode", providerCode);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = PaymentAssert.requireProductPrice("amount", amount);
    this.quantity = PaymentAssert.requireProductQty("quantity", quantity);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
  }

  public static ConfirmTargetPaymentRequest of(
      String targetType,
      String targetId,
      String itemTargetId,
      String providerCode,
      String paymentKey,
      BigDecimal amount,
      Long quantity,
      String idempotencyKey,
      String currency) {
    return ConfirmTargetPaymentRequest.builder()
        .targetType(targetType)
        .targetId(targetId)
        .itemTargetId(itemTargetId)
        .providerCode(providerCode)
        .paymentKey(paymentKey)
        .amount(amount)
        .quantity(quantity)
        .idempotencyKey(idempotencyKey)
        .currency(currency)
        .build();
  }
}
