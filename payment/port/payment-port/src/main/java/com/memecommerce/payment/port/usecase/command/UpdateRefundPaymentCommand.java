package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateRefundPaymentCommand {

  private final String orderId;
  private final String itemTargetId;
  private final long ver;
  private final String paymentKeyId;
  private final String paymentIntentId;

  public UpdateRefundPaymentCommand(
      String orderId,
      String itemTargetId,
      long ver,
      String paymentKeyId,
      String paymentIntentId) {

    validateAll(orderId, itemTargetId, ver, paymentKeyId, paymentIntentId);

    this.orderId = orderId;
    this.itemTargetId = itemTargetId;
    this.ver = ver;
    this.paymentKeyId = paymentKeyId;
    this.paymentIntentId = paymentIntentId;
  }

  private static void validateAll(
      String orderId,
      String itemTargetId,
      long ver,
      String paymentKeyId,
      String paymentIntentId) {

    // 1) ?袁⑤굡 野꺜筌?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("itemTargetId", itemTargetId),
            () -> ValidationAssert.requirePositive("ver", ver),
            () -> ValidationAssert.requireNonBlank("paymentKeyId", paymentKeyId),
            () -> ValidationAssert.requireNonBlank("paymentIntentId", paymentIntentId));

    // 2) 野껉퀣????됱뇚嚥?癰궰??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static UpdateRefundPaymentCommand of(
      String orderId,
      String itemTargetId,
      long ver,
      String paymentKeyId,
      String paymentIntentId) {

    return UpdateRefundPaymentCommand.builder()
        .orderId(orderId)
        .itemTargetId(itemTargetId)
        .ver(ver)
        .paymentKeyId(paymentKeyId)
        .paymentIntentId(paymentIntentId)
        .build();
  }
}