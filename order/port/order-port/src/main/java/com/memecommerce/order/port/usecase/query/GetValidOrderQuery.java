package com.memecommerce.order.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetValidOrderQuery {
  private final String orderId;
  private final String idempotencyKey;
  private final String orderSub;

  @Builder
  private GetValidOrderQuery(String orderId, String idempotencyKey, String orderSub) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId).trim();
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.orderSub = ValidationAssert.requireNonBlank("orderSub", orderSub).trim();
  }

  public static GetValidOrderQuery of(String orderId, String idempotencyKey, String orderSub) {
    return GetValidOrderQuery.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .orderSub(orderSub)
        .build();
  }
}
