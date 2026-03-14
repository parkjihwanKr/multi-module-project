package com.memecommerce.payment.port.usecase.query;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreatePaymentQuery {
  private final String orderId;
  private final String idempotencyKey;
  private final String productId;
  private final BigDecimal price;
  private final Long productQty;
  private final String provider;
  private final String providerPaymentKey;
  private final String providerStatus;

  @Builder
  private CreatePaymentQuery(
      String orderId, String idempotencyKey, String productId,
      BigDecimal price, Long productQty, String provider,
      String providerPaymentKey, String providerStatus){
    DomainAssert.requireNonNull("orderId", orderId);
    DomainAssert.requireNonNull("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonNull("productId", productId);

    if (price == null || price.signum() < 0)
      throw new PaymentCustomException(PaymentExceptionCode.PRICE_IS_POSITIVE);
    if (productQty <= 0)
      throw new PaymentCustomException(PaymentExceptionCode.QTY_IS_POSITIVE);

    DomainAssert.requireNonNull("provider", provider);
    DomainAssert.requireNonNull("providerPaymentKey", providerPaymentKey);
    DomainAssert.requireNonNull("providerStatus", providerStatus);

    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.price = price;
    this.productQty = productQty;

    this.provider = provider;
    this.providerPaymentKey = providerPaymentKey;
    this.providerStatus = providerStatus;
  }

  public static CreatePaymentQuery of(
      String orderId, String idempotencyKey, String productId,
      BigDecimal price, Long productQty, String provider,
      String providerPaymentKey, String providerStatus){
    return CreatePaymentQuery.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .price(price)
        .productQty(productQty)
        .provider(provider)
        .providerPaymentKey(providerPaymentKey)
        .providerStatus(providerStatus)
        .build();
  }
}
