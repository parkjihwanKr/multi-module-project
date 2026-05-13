package com.memecommerce.payment.port.usecase.command.provider;

import com.memecommerce.common.contract.ValidationAssert;

import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.request.ConfirmPaymentRequest;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmApplyProviderCommand {
  private final String orderId;
  private final String productId;
  private final String provider;
  private final String paymentKey;
  private final String idempotencyKey;
  private final BigDecimal productPrice;
  private final Long productQty;
  private final BigDecimal totalPrice;     // = price * qty
  private final String currency;           // ISO-4217 ("KRW")

  @Builder(toBuilder = true)
  private ConfirmApplyProviderCommand(
      String orderId, String productId, String provider, String paymentKey,
      String idempotencyKey, BigDecimal productPrice, Long productQty,
      BigDecimal totalPrice, String currency) {
    ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    PaymentAssert.requireProvider("provider", provider);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonBlank("currency", currency);

    PaymentAssert.requireNonNegativeAmount("productPrice", productPrice);
    PaymentAssert.requirePositiveQuantity("productQty", productQty);
    PaymentAssert.requireNonNegativeAmount("totalPrice", totalPrice);

    PaymentAssert.requireTotalAmount("totalPrice", productPrice, productQty, totalPrice);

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

  public static ConfirmApplyProviderCommand from(
      ConfirmPaymentRequest command, String productId, BigDecimal productPrice, Long productQty){
    return ConfirmApplyProviderCommand.builder()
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

  // ConfirmOrderPaymentRequest command,
  public static ConfirmApplyProviderCommand of(
      String orderId, String productId, String provider, String paymentKey,
      String idempotencyKey, BigDecimal productPrice, Long productQty, String currency){
    return ConfirmApplyProviderCommand.builder()
        .orderId(orderId)
        .productId(productId)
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
