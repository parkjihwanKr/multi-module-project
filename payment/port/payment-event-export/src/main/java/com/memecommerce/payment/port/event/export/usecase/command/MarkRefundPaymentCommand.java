package com.memecommerce.payment.port.event.export.usecase.command;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MarkRefundPaymentCommand {

  private final String id;
  private final long ver;
  private final Instant now;
  private final String paymentKeyId;
  private final String refundReason;

  @Builder
  private MarkRefundPaymentCommand(
      String id, long ver, Instant now, String paymentKeyId, String refundReason) {

    this.id = id;
    this.ver = ver;
    this.now = now;
    this.paymentKeyId = paymentKeyId;
    this.refundReason = refundReason;
  }

  public static MarkRefundPaymentCommand of(
      String id, long ver, Instant now, String paymentKeyId) {
    return MarkRefundPaymentCommand.builder()
        .id(id)
        .ver(ver)
        .now(now)
        .paymentKeyId(paymentKeyId)
        .refundReason("사용자 환불 요청")
        .build();
  }

  public static MarkRefundPaymentCommand of(
      String id, long ver, Instant now, String paymentKeyId, String refundReason) {
    return MarkRefundPaymentCommand.builder()
        .id(id)
        .ver(ver)
        .now(now)
        .paymentKeyId(paymentKeyId)
        .refundReason(refundReason)
        .build();
  }
}
