package com.memecommerce.order.port.usecase.general.result;

import com.memecommerce.order.domain.entity.Order;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelOrderResult {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;

  public static CancelOrderResult from(Order order){
    return CancelOrderResult.builder()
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
