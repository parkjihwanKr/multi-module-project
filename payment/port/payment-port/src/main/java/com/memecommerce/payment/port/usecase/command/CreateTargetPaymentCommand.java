package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.support.PaymentAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateTargetPaymentCommand {
  private final String targetType;
  private final String targetId;
  private final String targetItemId;
  private final String sub;
  private final String idempotencyKey;
  private final Long productQty;
  private final String provider;
  private final BigDecimal amount;
  private final String currency;
  private final String providerPaymentKey;
  private final String providerStatus;
  private final String paymentMethod;
  private final String approvedAt;
  private final String rawReceipt;

  @Builder
  private CreateTargetPaymentCommand(
      String targetType,
      String targetId,
      String targetItemId,
      String sub,
      String idempotencyKey,
      Long productQty,
      String provider,
      BigDecimal amount,
      String currency,
      String providerPaymentKey,
      String providerStatus,
      String paymentMethod,
      String approvedAt,
      String rawReceipt) {
    ValidationAssert.requireNonBlank("targetType", targetType);
    ValidationAssert.requireNonBlank("targetId", targetId);
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    PaymentAssert.requireProvider("provider", provider);
    PaymentAssert.requireProductPrice("amount", amount);
    PaymentAssert.requireProductQty("productQty", productQty);
    ValidationAssert.requireNonBlank("providerPaymentKey", providerPaymentKey);
    ValidationAssert.requireNonBlank("providerStatus", providerStatus);

    this.targetType = targetType;
    this.targetId = targetId;
    this.targetItemId = targetItemId;
    this.sub = sub;
    this.idempotencyKey = idempotencyKey;
    this.productQty = productQty;
    this.provider = provider;
    this.amount = amount;
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
    this.providerPaymentKey = providerPaymentKey;
    this.providerStatus = providerStatus;
    this.paymentMethod = paymentMethod;
    this.approvedAt = approvedAt;
    this.rawReceipt = rawReceipt;
  }

  public static CreateTargetPaymentCommand of(
      String targetType,
      String targetId,
      String targetItemId,
      String sub,
      String idempotencyKey,
      Long productQty,
      String provider,
      BigDecimal amount,
      String currency,
      String providerPaymentKey,
      String providerStatus,
      String paymentMethod,
      String approvedAt,
      String rawReceipt) {
    return CreateTargetPaymentCommand.builder()
        .targetType(targetType)
        .targetId(targetId)
        .targetItemId(targetItemId)
        .sub(sub)
        .idempotencyKey(idempotencyKey)
        .productQty(productQty)
        .provider(provider)
        .amount(amount)
        .currency(currency)
        .providerPaymentKey(providerPaymentKey)
        .providerStatus(providerStatus)
        .paymentMethod(paymentMethod)
        .approvedAt(approvedAt)
        .rawReceipt(rawReceipt)
        .build();
  }
}
