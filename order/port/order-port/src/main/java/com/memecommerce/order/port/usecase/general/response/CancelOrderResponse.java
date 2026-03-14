package com.memecommerce.order.port.usecase.general.response;

import com.memecommerce.order.domain.entity.Order;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelOrderResponse {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;

  public static CancelOrderResponse from(Order order){
    return CancelOrderResponse.builder()
        .orderId(order.getId())
        .productId(order.getProductId())
        .quantity(order.getQuantity())
        .orderedSub(order.getOrderedSub())
        .productOwnerSub(order.getProductOwnerSub())
        .idempotencyKey(order.getIdempotencyKey())
        .orderStatus(order.getStatus().getCode())
        .build();
  }
}
