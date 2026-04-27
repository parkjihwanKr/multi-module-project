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
  private final String productId;
  private final long ver;
  private final String paymentKeyId;
  private final String paymentIntentId;

  public UpdateRefundPaymentCommand(
      String orderId,
      String productId,
      long ver,
      String paymentKeyId,
      String paymentIntentId) {

    validateAll(orderId, productId, ver, paymentKeyId, paymentIntentId);

    this.orderId = orderId;
    this.productId = productId;
    this.ver = ver;
    this.paymentKeyId = paymentKeyId;
    this.paymentIntentId = paymentIntentId;
  }

  private static void validateAll(
      String orderId,
      String productId,
      long ver,
      String paymentKeyId,
      String paymentIntentId) {

    // 1) ?꾨뱶 寃利?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("productId", productId),
            () -> ValidationAssert.requirePositive("ver", ver),
            () -> ValidationAssert.requireNonBlank("paymentKeyId", paymentKeyId),
            () -> ValidationAssert.requireNonBlank("paymentIntentId", paymentIntentId));

    // 2) 寃곗젣 ?덉쇅濡?蹂??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static UpdateRefundPaymentCommand of(
      String orderId,
      String productId,
      long ver,
      String paymentKeyId,
      String paymentIntentId) {

    return UpdateRefundPaymentCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .ver(ver)
        .paymentKeyId(paymentKeyId)
        .paymentIntentId(paymentIntentId)
        .build();
  }
}