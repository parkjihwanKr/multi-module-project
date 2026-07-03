package com.memecommerce.order.port.query.usecase;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetValidOrderQuery {
  private final String orderId;
  private final String idempotencyKey;
  private final String orderSub;

  @Builder
  private GetValidOrderQuery(String orderId, String idempotencyKey, String orderSub) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.orderSub = orderSub;
  }

  public static GetValidOrderQuery of(String orderId, String idempotencyKey, String orderSub) {
    return GetValidOrderQuery.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .orderSub(orderSub)
        .build();
  }
}
