package com.memecommerce.payment.port.export.usecase.command;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmApplyPaymentCommand {

  private final String orderId;
  private final String targetItemId;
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
      String targetItemId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice,
      String currency) {

    this.orderId = orderId;
    this.targetItemId = targetItemId;
    this.provider = provider;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.productPrice = productPrice;
    this.productQty = productQty;
    this.totalPrice = totalPrice;
    this.currency = currency;
  }

  public static ConfirmApplyPaymentCommand of(
      String orderId,
      String targetItemId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      String currency) {

    return ConfirmApplyPaymentCommand.builder()
        .orderId(orderId)
        .targetItemId(targetItemId)
        .provider(provider)
        .paymentKey(paymentKey)
        .idempotencyKey(idempotencyKey)
        .productPrice(productPrice)
        .productQty(productQty)
        .totalPrice(productPrice.multiply(BigDecimal.valueOf(productQty)))
        .currency(currency)
        .build();
  }
}
