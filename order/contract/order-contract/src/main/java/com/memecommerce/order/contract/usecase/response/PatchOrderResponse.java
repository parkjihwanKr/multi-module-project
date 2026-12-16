package com.memecommerce.order.contract.usecase.response;

import java.time.Instant;
import com.memecommerce.common.contract.response.UseCaseSupport;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchOrderResponse {
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String itemOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;
  private final String expiresAt;

  public static PatchOrderResponse of(
      String orderId,
      String targetType,
      String targetId,
      Long quantity,
      String itemOwnerSub,
      String orderedSub,
      String idempotencyKey,
      String orderStatus,
      Instant expiresAt) {
    return PatchOrderResponse.builder()
        .orderId(orderId)
        .targetType(targetType)
        .targetId(targetId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .itemOwnerSub(itemOwnerSub)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .expiresAt(UseCaseSupport.isoInstant(expiresAt))
        .build();
  }
}
