package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.contract.support.OrderContractAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentRequest {

  private final String orderId;
  private final String idempotencyKey;

  private final String targetType;
  private final String targetId;
  private final Long productQty;
  private final Long amount;

  private final String provider;
  private final String providerMethod;
  private final String paymentKey;
  private final String currency;
  private final String approvedAt;
  private final String rawReceipt;

  @Builder
  public ConfirmOrderPaymentRequest(
      String orderId,
      String idempotencyKey,
      String targetType,
      String targetId,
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
        targetType,
        targetId,
        productQty,
        amount,
        provider,
        paymentKey,
        currency);

    this.orderId = orderId;
    this.targetType = OrderContractAssert.normalizeType("targetType", targetType);
    this.targetId = targetId;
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
      String targetType,
      String targetId,
      Long productQty,
      Long amount,
      String provider,
      String paymentKey,
      String currency) {

    // 1) ?⑤벏????명??野꺜筌?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("targetType", targetType),
            () -> ValidationAssert.requireNonBlank("targetId", targetId));

    // 2) Payment ?袁⑤굡 野꺜筌?
    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            // () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("paymentKey", paymentKey));
            // () -> PaymentAssert.requireCurrency("currency", currency),
            // () -> PaymentAssert.requirePositiveAmount("amount", amount),
            // () -> PaymentAssert.requireProductQty("productQty", productQty));
  }

  public static ConfirmOrderPaymentRequest of(
      String orderId,
      String targetType,
      String targetId,
      String idempotencyKey,
      String provider,
      String paymentKey,
      String currency,
      Long amount,
      String providerMethod,
      String approvedAt,
      Long productQty,
      String rawReceipt) {

    return ConfirmOrderPaymentRequest.builder()
        .orderId(orderId)
        .targetType(targetType)
        .targetId(targetId)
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
