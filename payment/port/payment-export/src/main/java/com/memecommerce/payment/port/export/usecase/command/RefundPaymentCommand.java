package com.memecommerce.payment.port.export.usecase.command;

import com.memecommerce.payment.port.export.snapshot.RefundPaymentSnapshot;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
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

  public RefundPaymentCommand(
      String orderId,
      String targetItemId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey,
      String provider,
      Long expectedVer) {
    this.orderId = orderId;
    this.targetItemId = targetItemId;
    this.paymentKeyId = paymentKeyId;
    this.cancelReason = cancelReason;
    this.cancelAmount = cancelAmount;
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = idempotencyKey;
    this.provider = provider;
    this.expectedVer = expectedVer;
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

  public static RefundPaymentCommand from(
      RefundPaymentSnapshot refundPaymentSnapshot, String cancelReason) {
    return RefundPaymentCommand.builder()
        .orderId(refundPaymentSnapshot.getOrderId())
        .targetItemId(refundPaymentSnapshot.getTargetItemId())
        .paymentKeyId(refundPaymentSnapshot.getPaymentKey())
        .cancelReason(cancelReason == null ? refundPaymentSnapshot.getRefundReason() : cancelReason)
        .cancelAmount(refundPaymentSnapshot.getAmount())
        .idempotencyKey(refundPaymentSnapshot.getIdempotencyKey())
        .provider(refundPaymentSnapshot.getProvider())
        .expectedVer(refundPaymentSnapshot.getVer())
        .build();
  }
}
