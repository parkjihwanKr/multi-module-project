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

  private final String itemTargetId;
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
      String itemTargetId,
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
        itemTargetId,
        productQty,
        amount,
        provider,
        paymentKey,
        currency);

    this.orderId = orderId;
    this.itemTargetId = itemTargetId;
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
      String itemTargetId,
      Long productQty,
      Long amount,
      String provider,
      String paymentKey,
      String currency) {

    // 1) ?⑤벏????명??野꺜筌?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("itemTargetId", itemTargetId));

    // 2) Payment ?袁⑤굡 野꺜筌?
    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("paymentKey", paymentKey),
            () -> PaymentAssert.requireCurrency("currency", currency),
            () -> PaymentAssert.requirePositiveAmount("amount", amount),
            () -> PaymentAssert.requireProductQty("productQty", productQty));

    // 3) ?癒?쑎 癰귣쵑鍮
    errors.merge(paymentErrors);

    // 4) 野껉퀣????됱뇚嚥?癰궰??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static ConfirmPaymentCommand of(
      String orderId,
      String itemTargetId,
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
        .itemTargetId(itemTargetId)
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