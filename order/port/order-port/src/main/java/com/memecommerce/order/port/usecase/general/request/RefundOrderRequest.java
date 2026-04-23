package com.memecommerce.order.port.usecase.general.request;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundOrderRequest {
  private final String sub;
  private final String orderId;
  private final String productId;
  private final String idempotencyKey;
  private final String paymentKey;
  private final String reasonCode;

  public RefundOrderRequest(
      String sub,
      String orderId,
      String productId,
      String idempotencyKey,
      String paymentKey,
      String reasonCode) {
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("productId", productId);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("paymentKey", paymentKey);
    DomainAssert.requireNonBlank("reasonCode", reasonCode);

    this.sub = sub;
    this.orderId = orderId;
    this.productId = productId;
    this.idempotencyKey = idempotencyKey;
    this.paymentKey = paymentKey;
    this.reasonCode = reasonCode;
  }

  public static RefundOrderRequest of(
      String sub,
      String orderId,
      String productId,
      String idempotencyKey,
      String paymentKey,
      String reasonCode) {
    return RefundOrderRequest.builder()
        .sub(sub)
        .orderId(orderId)
        .productId(productId)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .reasonCode(reasonCode)
        .build();
  }
}
