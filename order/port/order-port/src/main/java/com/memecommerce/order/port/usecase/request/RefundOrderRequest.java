package com.memecommerce.order.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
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
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    ValidationAssert.requireNonBlank("reasonCode", reasonCode);

    this.sub = sub;
    this.orderId = orderId;
    this.productId = productId;
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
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
    return new RefundOrderRequest(sub, orderId, productId, idempotencyKey, paymentKey, reasonCode);
  }
}
