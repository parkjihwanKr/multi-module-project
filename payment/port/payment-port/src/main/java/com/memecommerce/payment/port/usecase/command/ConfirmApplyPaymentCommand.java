package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmApplyPaymentCommand {

  private final String orderId;
  private final String itemTargetId;
  private final String provider;
  private final String paymentKey;
  private final String idempotencyKey;
  private final BigDecimal productPrice;
  private final Long productQty;
  private final BigDecimal totalPrice;
  private final String currency;

  @Builder(toBuilder = true)
  private ConfirmApplyPaymentCommand(
      String orderId,
      String itemTargetId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice,
      String currency) {

    validateAll(
        orderId,
        itemTargetId,
        provider,
        paymentKey,
        idempotencyKey,
        productPrice,
        productQty,
        totalPrice,
        currency);

    this.orderId = orderId;
    this.itemTargetId = itemTargetId;
    this.provider = provider;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.productPrice = productPrice;
    this.productQty = productQty;
    this.totalPrice = totalPrice;
    this.currency = currency;
  }

  private static void validateAll(
      String orderId,
      String itemTargetId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice,
      String currency) {

    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("itemTargetId", itemTargetId));

    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("paymentKey", paymentKey),
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            () -> PaymentAssert.requireCurrency("currency", currency),
            () -> PaymentAssert.requireProductPrice("productPrice", productPrice),
            () -> PaymentAssert.requireProductQty("productQty", productQty),
            () -> PaymentAssert.requireTotalPrice("totalPrice", totalPrice));

    errors.merge(paymentErrors);

    if (!errors.hasErrors()) {
      errors =
          ValidationAssert.collect(
              () ->
                  PaymentAssert.requireTotalAmount(
                      "totalPrice", productPrice, productQty, totalPrice));
    }

    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static ConfirmApplyPaymentCommand from(
      ConfirmOrderPaymentRequest command,
      String itemTargetId,
      BigDecimal productPrice,
      Long productQty) {

    return ConfirmApplyPaymentCommand.builder()
        .orderId(command.getOrderId())
        .itemTargetId(itemTargetId)
        .provider(command.getProviderCode())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .productPrice(productPrice)
        .productQty(productQty)
        .totalPrice(productPrice.multiply(BigDecimal.valueOf(productQty)))
        .currency(command.getCurrency())
        .build();
  }
}
