package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.time.Instant;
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
      String orderId, String idempotencyKey,
      String productId, Long productQty, Long amount,
      String provider, String paymentKey, String currency,
      String providerMethod, String approvedAt, String rawReceipt){
    DomainAssert.requireNonNull("orderId", orderId);
    DomainAssert.requireNonNull("productId", productId);
    DomainAssert.requireNonNull("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonNull("provider", provider);
    DomainAssert.requireNonNull("paymentKey", paymentKey);

    // TODO : Enum 검증을 추가해야 할 듯?
    DomainAssert.requireNonNull("currency", currency);
    if (amount > 0L)
      throw new PaymentCustomException(PaymentExceptionCode.PRICE_IS_POSITIVE);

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

  public static ConfirmPaymentCommand of(
      String orderId, String productId, String idempotencyKey, String provider,
      String paymentKey, String currency, Long amount, String providerMethod,
      String approvedAt, Long productQty, String rawReceipt){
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
