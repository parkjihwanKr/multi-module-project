package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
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
  private MarkRefundPaymentCommand(
      String id,
      long ver,
      Instant now,
      String paymentKeyId) {

    validateAll(id, ver, now, paymentKeyId);

    this.id = id;
    this.ver = ver;
    this.now = now;
    this.paymentKeyId = paymentKeyId;
  }

  private static void validateAll(String id, long ver, Instant now, String paymentKeyId) {
    // 1) ?꾨뱶 寃利?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("id", id),
            () -> ValidationAssert.requireNonNegative("ver", ver),
            () -> ValidationAssert.requireNonNull("now", now),
            () -> ValidationAssert.requireNonBlank("paymentKeyId", paymentKeyId));

    // 2) 寃곗젣 ?덉쇅濡?蹂??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static MarkRefundPaymentCommand of(
      String id,
      long ver,
      Instant now,
      String paymentKeyId) {

    return MarkRefundPaymentCommand.builder()
        .id(id)
        .ver(ver)
        .now(now)
        .paymentKeyId(paymentKeyId)
        .build();
  }
}
