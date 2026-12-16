package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.PaymentOutboundConstants;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmApplyProviderCommand {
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
  private ConfirmApplyProviderCommand(
      String orderId,
      String targetItemId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice,
      String currency) {
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.provider = PaymentAssert.requireProvider("provider", provider);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.targetItemId = ValidationAssert.requireNonBlank("targetItemId", targetItemId);
    this.currency = PaymentAssert.requireCurrency("currency", currency);

    PaymentAssert.requireNonNegativeAmount("productPrice", productPrice);
    PaymentAssert.requirePositiveQuantity("productQty", productQty);
    PaymentAssert.requireNonNegativeAmount("totalPrice", totalPrice);
    PaymentAssert.requireTotalAmount("totalPrice", productPrice, productQty, totalPrice);

    this.productPrice = productPrice;
    this.productQty = productQty;
    this.totalPrice = totalPrice;
  }

  public static ConfirmApplyProviderCommand of(
      String orderId,
      String targetItemId,
      String provider,
      String paymentKey,
      String idempotencyKey,
      BigDecimal productPrice,
      Long productQty,
      String currency) {
    return ConfirmApplyProviderCommand.builder()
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

  public static ConfirmApplyProviderCommand of(
      String orderId,
      String targetItemId,
      String paymentKey,
      String idempotencyKey,
      Long productPrice,
      Long totalPrice,
      String currency) {
    return ConfirmApplyProviderCommand.builder()
        .orderId(orderId)
        .targetItemId(targetItemId)
        .provider(PaymentOutboundConstants.PROVIDER_TOSS)
        .paymentKey(paymentKey)
        .idempotencyKey(idempotencyKey)
        .productPrice(BigDecimal.valueOf(productPrice))
        .productQty(1L)
        .totalPrice(BigDecimal.valueOf(totalPrice))
        .currency(currency)
        .build();
  }
}
