package com.memecommerce.order.contract.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundOrderResponse {
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final String idempotencyKey;
  private final String status;
  private final boolean reviewPending;

  public static RefundOrderResponse of(
      String orderId, String targetType, String targetId, String idempotencyKey, String status) {
    ValidationAssert.requireNonBlank("orderId", orderId);

    return RefundOrderResponse.builder()
        .orderId(orderId)
        .targetType(targetType)
        .targetId(targetId)
        .idempotencyKey(idempotencyKey)
        .status(status)
        .build();
  }
}
