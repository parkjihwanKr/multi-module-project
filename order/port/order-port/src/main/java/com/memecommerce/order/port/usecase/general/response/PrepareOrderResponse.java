package com.memecommerce.order.port.usecase.general.response;

import com.memecommerce.order.domain.entity.Order;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderResponse {
  private final String orderId;
  private final String idempotencyKey;
  private final String reservedAt;
  private final boolean duplicated;

  public static PrepareOrderResponse from(
      Order order, Long reservedAt, boolean isDuplicated){
    return PrepareOrderResponse.builder()
        .orderId(order.getId())
        .idempotencyKey(order.getIdempotencyKey())
        .reservedAt(reservedAt.toString())
        .duplicated(isDuplicated)
        .build();
  }
}
