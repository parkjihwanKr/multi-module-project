package com.memecommerce.payment.contract.usecase.response;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmTargetPaymentResponse {
  private final String paymentId;
  private final String targetType;
  private final String targetId;
  private final String targetItemId;
  private final String idempotencyKey;
  private final BigDecimal amount;
  private final String currency;
  private final String provider;
  private final String providerPaymentKey;
  private final String providerStatus;
  private final String paymentMethod;
  private final String approvedAt;
  private final String rawReceipt;
  private final String paymentStatus;

  @Builder
  private ConfirmTargetPaymentResponse(
      String paymentId,
      String targetType,
      String targetId,
      String targetItemId,
      String idempotencyKey,
      BigDecimal amount,
      String currency,
      String provider,
      String providerPaymentKey,
      String providerStatus,
      String paymentMethod,
      String approvedAt,
      String rawReceipt,
      String paymentStatus) {
    this.paymentId = paymentId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.targetItemId = targetItemId;
    this.idempotencyKey = idempotencyKey;
    this.amount = amount;
    this.currency = currency;
    this.provider = provider;
    this.providerPaymentKey = providerPaymentKey;
    this.providerStatus = providerStatus;
    this.paymentMethod = paymentMethod;
    this.approvedAt = approvedAt;
    this.rawReceipt = rawReceipt;
    this.paymentStatus = paymentStatus;
  }

  public static ConfirmTargetPaymentResponse of(
      String paymentId,
      String targetType,
      String targetId,
      String targetItemId,
      String idempotencyKey,
      BigDecimal amount,
      String currency,
      String provider,
      String providerPaymentKey,
      String providerStatus,
      String paymentMethod,
      String approvedAt,
      String rawReceipt,
      String paymentStatus) {
    return ConfirmTargetPaymentResponse.builder()
        .paymentId(paymentId)
        .targetType(targetType)
        .targetId(targetId)
        .targetItemId(targetItemId)
        .idempotencyKey(idempotencyKey)
        .amount(amount)
        .currency(currency)
        .provider(provider)
        .providerPaymentKey(providerPaymentKey)
        .providerStatus(providerStatus)
        .paymentMethod(paymentMethod)
        .approvedAt(approvedAt)
        .rawReceipt(rawReceipt)
        .paymentStatus(paymentStatus)
        .build();
  }
}
