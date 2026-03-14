package com.memecommerce.order.port.usecase.general.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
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
  private final String status;

  public RefundOrderRequest(
      String sub, String orderId, String productId, String idempotencyKey,
      String paymentKey, String reasonCode, String status){
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("productId", productId);

    // 멱등키/결제키는 환불 커맨드에서 사실상 필수 (Toss refund + outbox dedup)
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("paymentKey", paymentKey);

    // reason/reasonCode는 optional (들어오면 공백 금지 정도만)
    if (reasonCode != null && reasonCode.isBlank())
      throw new OrderCustomException(OrderExceptionCode.NOT_BLANK_REASON_CODE);

    // OrderStatus는 SHIPPING, PAID만 허용
    if (!OrderStatus.isAllowedRefundStatus(status))
      throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);

    this.sub = sub;
    this.orderId = orderId;
    this.productId = productId;
    this.idempotencyKey = idempotencyKey;
    this.paymentKey = paymentKey;
    this.reasonCode = reasonCode;
    this.status = status;
  }

  public static RefundOrderRequest of(
      String sub, String orderId, String productId,
      String idempotencyKey, String paymentKey, String reasonCode, String status){
    return RefundOrderRequest.builder()
        .sub(sub)
        .orderId(orderId)
        .productId(productId)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .reasonCode(reasonCode)
        .status(status)
        .build();
  }
}
