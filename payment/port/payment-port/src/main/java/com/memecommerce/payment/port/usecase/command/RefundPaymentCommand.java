package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundPaymentCommand {
  private final String orderId;
  private final String targetItemId;
  private final String paymentKeyId;
  private final String cancelReason;
  private final Long cancelAmount;
  private final Long taxFreeAmount;
  private final String idempotencyKey;
  private final String provider;
  private final Long expectedVer;

  @Builder
  private RefundPaymentCommand(
      String orderId,
      String targetItemId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey,
      String provider,
      Long expectedVer) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.targetItemId = targetItemId;
    this.paymentKeyId = ValidationAssert.requireNonBlank("paymentKeyId", paymentKeyId);
    this.cancelReason = ValidationAssert.requireNonBlank("cancelReason", cancelReason);
    this.cancelAmount = ValidationAssert.requirePositive("cancelAmount", cancelAmount);
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.provider = ValidationAssert.requireNonBlank("provider", provider);
    this.expectedVer = ValidationAssert.requirePositive("expectedVer", expectedVer);
  }

  public static RefundPaymentCommand of(
      String orderId,
      String targetItemId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey,
      String provider,
      Long expectedVer) {
    return RefundPaymentCommand.builder()
        .orderId(orderId)
        .targetItemId(targetItemId)
        .paymentKeyId(paymentKeyId)
        .cancelReason(cancelReason)
        .cancelAmount(cancelAmount)
        .taxFreeAmount(taxFreeAmount)
        .idempotencyKey(idempotencyKey)
        .provider(provider)
        .expectedVer(expectedVer)
        .build();
  }
}
