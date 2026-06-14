package com.memecommerce.payment.port.usecase.response;

import com.memecommerce.payment.domain.entity.Payment;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmTargetPaymentResponse {
  private final String paymentId;
  private final String targetType;
  private final String targetId;
  private final String itemTargetId;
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
      String itemTargetId,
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
    this.itemTargetId = itemTargetId;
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
      Payment payment,
      String providerStatus,
      String paymentMethod,
      String approvedAt,
      String rawReceipt) {
    return ConfirmTargetPaymentResponse.builder()
        .paymentId(payment.getId())
        .targetType(payment.getTargetType() == null ? null : payment.getTargetType().getCode())
        .targetId(payment.getTargetId())
        .itemTargetId(payment.getItemTargetId())
        .idempotencyKey(payment.getPaymentIntentId())
        .amount(payment.getAmount())
        .currency(payment.getCurrency())
        .provider(payment.getProvider() == null ? null : payment.getProvider().getCode())
        .providerPaymentKey(payment.getPaymentKeyId())
        .providerStatus(providerStatus)
        .paymentMethod(paymentMethod)
        .approvedAt(approvedAt)
        .rawReceipt(rawReceipt)
        .paymentStatus(payment.getStatus() == null ? null : payment.getStatus().getCode())
        .build();
  }
}
