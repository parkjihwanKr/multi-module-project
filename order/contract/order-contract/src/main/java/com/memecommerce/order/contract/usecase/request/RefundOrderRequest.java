package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.contract.support.OrderContractAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundOrderRequest {
  private final String sub;
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final String idempotencyKey;
  private final String paymentKey;
  private final String reasonCode;

  public RefundOrderRequest(
      String sub,
      String orderId,
      String targetType,
      String targetId,
      String idempotencyKey,
      String paymentKey,
      String reasonCode) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("targetType", targetType);
    ValidationAssert.requireNonBlank("targetId", targetId);
    OrderContractAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    ValidationAssert.requireNonBlank("reasonCode", reasonCode);

    this.sub = sub;
    this.orderId = orderId;
    this.targetType = OrderContractAssert.normalizeType("targetType", targetType);
    this.targetId = targetId;
    this.idempotencyKey =
        OrderContractAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.paymentKey = paymentKey;
    this.reasonCode = reasonCode;
  }

  public static RefundOrderRequest of(
      String sub,
      String orderId,
      String targetType,
      String targetId,
      String idempotencyKey,
      String paymentKey,
      String reasonCode) {
    return new RefundOrderRequest(
        sub, orderId, targetType, targetId, idempotencyKey, paymentKey, reasonCode);
  }
}
