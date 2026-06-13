package com.memecommerce.payment.port.usecase.command.provider;

import com.memecommerce.common.contract.ValidationAssert;

import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.PaymentOutboundConstants;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmApplyProviderCommand {
  private final String orderId;
  private final String itemTargetId;
  private final String provider;
  private final String paymentKey;
  private final String idempotencyKey;
  private final BigDecimal productPrice;
  private final Long productQty;
  private final BigDecimal totalPrice;     // = price * qty
  private final String currency;           // ISO-4217 ("KRW")

  @Builder(toBuilder = true)
  private ConfirmApplyProviderCommand(
      String orderId, String itemTargetId, String provider, String paymentKey,
      String idempotencyKey, BigDecimal productPrice, Long productQty,
      BigDecimal totalPrice, String currency) {
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.provider = PaymentAssert.requireProvider("provider", provider);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.itemTargetId = ValidationAssert.requireNonBlank("itemTargetId", itemTargetId);
    this.currency = PaymentAssert.requireCurrency("currency", currency);

    PaymentAssert.requireNonNegativeAmount("productPrice", productPrice);
    PaymentAssert.requirePositiveQuantity("productQty", productQty);
    PaymentAssert.requireNonNegativeAmount("totalPrice", totalPrice);

    PaymentAssert.requireTotalAmount("totalPrice", productPrice, productQty, totalPrice);

    this.productPrice = productPrice;
    this.productQty = productQty;
    this.totalPrice = totalPrice;
  }

  public static ConfirmApplyProviderCommand from(
      ConfirmOrderPaymentRequest command, String itemTargetId, BigDecimal productPrice, Long productQty){
    return ConfirmApplyProviderCommand.builder()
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

  // ConfirmOrderPaymentRequest command,
  public static ConfirmApplyProviderCommand of(
      String orderId, String itemTargetId, String provider, String paymentKey,
      String idempotencyKey, BigDecimal productPrice, Long productQty, String currency){
    return ConfirmApplyProviderCommand.builder()
        .orderId(orderId)
        .itemTargetId(itemTargetId)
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
      String orderId, String itemTargetId, String paymentKey,
      String idempotencyKey, Long productPrice, Long totalPrice,
      String currency){
    return ConfirmApplyProviderCommand.builder()
        .orderId(orderId)
        .itemTargetId(itemTargetId)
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
