package com.memecommerce.order.port.usecase.result;

import com.memecommerce.order.domain.entity.Order;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateOrderResult {
  private final String orderId;
  private final String orderType;
  private final String productId;
  private final Long quantity;
  private final String itemOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;
  private final String expiresAt;

  public static CreateOrderResult from(Order order){
    return CreateOrderResult.builder()
        .orderId(order.getId())
        .orderType(order.getOrderType().getCode())
        .productId(order.getTargetId())
        .quantity(order.getQuantity())
        .orderedSub(order.getOrderedSub())
        .itemOwnerSub(order.getItemOwnerSub())
        .idempotencyKey(order.getIdempotencyKey())
        .orderStatus(order.getStatus().getCode())
        .build();
  }
}
