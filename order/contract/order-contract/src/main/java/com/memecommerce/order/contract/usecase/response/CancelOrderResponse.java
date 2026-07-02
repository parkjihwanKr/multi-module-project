package com.memecommerce.order.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelOrderResponse {
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String itemOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;

  public static CancelOrderResponse of(
      String orderId,
      String targetType,
      String targetId,
      Long quantity,
      String itemOwnerSub,
      String orderedSub,
      String idempotencyKey,
      String orderStatus) {
    return CancelOrderResponse.builder()
        .orderId(orderId)
        .targetType(targetType)
        .targetId(targetId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .itemOwnerSub(itemOwnerSub)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .build();
  }
}
