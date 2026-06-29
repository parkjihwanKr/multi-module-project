package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MarkRefundPaymentCommand {
  private final String id;
  private final long ver;
  private final Instant now;
  private final String paymentKeyId;

  @Builder
  private MarkRefundPaymentCommand(String id, long ver, Instant now, String paymentKeyId) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ver = ValidationAssert.requirePositive("ver", ver);
    this.now = ValidationAssert.requireNonNull("now", now);
    this.paymentKeyId = ValidationAssert.requireNonBlank("paymentKeyId", paymentKeyId);
  }

  public static MarkRefundPaymentCommand of(
      String id, long ver, Instant now, String paymentKeyId) {
    return MarkRefundPaymentCommand.builder()
        .id(id)
        .ver(ver)
        .now(now)
        .paymentKeyId(paymentKeyId)
        .build();
  }
}
