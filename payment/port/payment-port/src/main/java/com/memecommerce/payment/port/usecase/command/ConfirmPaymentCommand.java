package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmPaymentCommand {

  private final String orderId;
  private final String idempotencyKey;

  private final String productId;
  private final Long productQty;
  private final Long amount;

  private final String provider;
  private final String providerMethod;
  private final String paymentKey;
  private final String currency;
  private final String approvedAt;
  private final String rawReceipt;

  @Builder
  public ConfirmPaymentCommand(
      String orderId,
      String idempotencyKey,
      String productId,
      Long productQty,
      Long amount,
      String provider,
      String paymentKey,
      String currency,
      String providerMethod,
      String approvedAt,
      String rawReceipt) {

    validateAll(
        orderId,
        idempotencyKey,
        productId,
        productQty,
        amount,
        provider,
        paymentKey,
        currency);

    this.orderId = orderId;
    this.productId = productId;
    this.idempotencyKey = idempotencyKey;
    this.provider = provider;
    this.paymentKey = paymentKey;
    this.currency = currency;
    this.amount = amount;
    this.providerMethod = providerMethod;
    this.approvedAt = approvedAt;
    this.productQty = productQty;
    this.rawReceipt = rawReceipt;
  }

  private static void validateAll(
      String orderId,
      String idempotencyKey,
      String productId,
      Long productQty,
      Long amount,
      String provider,
      String paymentKey,
      String currency) {

    // 1) 怨듯넻 ?앸퀎??寃利?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("productId", productId));

    // 2) Payment ?꾨뱶 寃利?
    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("paymentKey", paymentKey),
            () -> PaymentAssert.requireCurrency("currency", currency),
            () -> PaymentAssert.requirePositiveAmount("amount", amount),
            () -> PaymentAssert.requireProductQty("productQty", productQty));

    // 3) ?먮윭 蹂묓빀
    errors.merge(paymentErrors);

    // 4) 寃곗젣 ?덉쇅濡?蹂??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static ConfirmPaymentCommand of(
      String orderId,
      String productId,
      String idempotencyKey,
      String provider,
      String paymentKey,
      String currency,
      Long amount,
      String providerMethod,
      String approvedAt,
      Long productQty,
      String rawReceipt) {

    return ConfirmPaymentCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .idempotencyKey(idempotencyKey)
        .provider(provider)
        .paymentKey(paymentKey)
        .currency(currency)
        .amount(amount)
        .providerMethod(providerMethod)
        .approvedAt(approvedAt)
        .productQty(productQty)
        .rawReceipt(rawReceipt)
        .build();
  }
}