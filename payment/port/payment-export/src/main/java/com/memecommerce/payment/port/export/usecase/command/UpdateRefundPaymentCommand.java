package com.memecommerce.payment.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UpdateRefundPaymentCommand {

  private final String orderId;
  private final String targetItemId;
  private final long ver;
  private final String paymentKeyId;
  private final String paymentIntentId;

  @Builder
  public UpdateRefundPaymentCommand(
      String orderId, String targetItemId,
      long ver, String paymentKeyId, String paymentIntentId) {
    this.orderId = orderId;
    this.targetItemId = targetItemId;
    this.ver = ver;
    this.paymentKeyId = paymentKeyId;
    this.paymentIntentId = paymentIntentId;
  }

  public static UpdateRefundPaymentCommand of(
      String orderId, String targetItemId,
      long ver, String paymentKeyId, String paymentIntentId) {

    return UpdateRefundPaymentCommand.builder()
        .orderId(orderId)
        .targetItemId(targetItemId)
        .ver(ver)
        .paymentKeyId(paymentKeyId)
        .paymentIntentId(paymentIntentId)
        .build();
  }
}