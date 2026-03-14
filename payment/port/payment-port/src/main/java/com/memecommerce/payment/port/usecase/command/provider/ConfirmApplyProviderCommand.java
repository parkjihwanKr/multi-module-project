package com.memecommerce.payment.port.usecase.command.provider;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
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
  private final BigDecimal productPrice;   // 단가
  private final Long productQty;// 수량
  private final BigDecimal totalPrice;     // = price * qty
  private final String currency;           // ISO-4217 ("KRW")

  @Builder(toBuilder = true)
  private ConfirmApplyProviderCommand(
      String orderId, String productId, String provider, String paymentKey,
      String idempotencyKey, BigDecimal productPrice, Long productQty,
      BigDecimal totalPrice, String currency) {
    DomainAssert.requireNonBlank("paymentKey", paymentKey);
    DomainAssert.requireNonBlank("provider", provider);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("productId", productId);
    DomainAssert.requireNonBlank("currency", currency);

    if (productPrice == null || productPrice.signum() < 0)
      throw new IllegalArgumentException("productPrice must be >= 0");
    if (productQty == null || productQty < 1)
      throw new IllegalArgumentException("productQty must be >= 1");
    if (totalPrice == null || totalPrice.signum() < 0)
      throw new IllegalArgumentException("totalPrice must be >= 0");

    if (productPrice.multiply(
        BigDecimal.valueOf(productQty)).compareTo(totalPrice) != 0)
      throw new IllegalArgumentException(
          "totalPrice must equal productPrice * productQty");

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
      ConfirmPaymentCommand command, String productId, BigDecimal productPrice, Long productQty){
    return ConfirmApplyProviderCommand.builder()
        .orderId(command.getOrderId())
        .productId(productId)
        .provider(command.getProvider())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .productPrice(productPrice)
        .productQty(productQty)
        .currency(command.getCurrency())
        .build();
  }
}
