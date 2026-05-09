package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.request.ConfirmPaymentRequest;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmApplyPaymentCommand {

  private final String orderId;
  private final String productId;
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
      String productId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice,
      String currency) {

    validateAll(
        orderId,
        productId,
        provider,
        paymentKey,
        idempotencyKey,
        productPrice,
        productQty,
        totalPrice,
        currency);

    this.orderId = orderId;
    this.productId = productId;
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
      String productId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice,
      String currency) {

    // 1) 怨듯넻 ?앸퀎??寃利?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("productId", productId));

    // 2) Payment ?꾨찓???꾨뱶 寃利?
    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("paymentKey", paymentKey),
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            () -> PaymentAssert.requireCurrency("currency", currency),
            () -> PaymentAssert.requireProductPrice("productPrice", productPrice),
            () -> PaymentAssert.requireProductQty("productQty", productQty),
            () -> PaymentAssert.requireTotalPrice("totalPrice", totalPrice));

    // 3) ?먮윭 蹂묓빀
    errors.merge(paymentErrors);

    // 4) 議고빀 寃利?
    if (!errors.hasErrors()) {
      errors =
          ValidationAssert.collect(
              () ->
                  PaymentAssert.requireTotalAmount(
                      "totalPrice", productPrice, productQty, totalPrice));
    }

    // 5) 寃곗젣 ?덉쇅濡?蹂??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static ConfirmApplyPaymentCommand from(
      ConfirmPaymentRequest command,
      String productId,
      BigDecimal productPrice,
      Long productQty) {

    return ConfirmApplyPaymentCommand.builder()
        .orderId(command.getOrderId())
        .productId(productId)
        .provider(command.getProvider())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .productPrice(productPrice)
        .productQty(productQty)
        .totalPrice(productPrice.multiply(BigDecimal.valueOf(productQty)))
        .currency(command.getCurrency())
        .build();
  }
}