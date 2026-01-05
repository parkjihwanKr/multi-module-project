package com.memecommerce.order.port.dto;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class PrepareOrderPortResult {
  private final String id;
  private final OrderStatus status;
  private final String idempotencyKey;
  private final String productId;
  private final Long quantity;
  private final String orderedSub;
  private final boolean isDuplicated;

  public PrepareOrderPortResult(
      String id, OrderStatus status, String idempotencyKey,
      String productId, Long quantity, String orderedSub, boolean isDuplicated){
    this.id = id;
    this.status = status;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.isDuplicated = isDuplicated;
  }

  public static PrepareOrderPortResult from(Order order, boolean isDuplicated){
    return PrepareOrderPortResult.builder()
        .id(order.getId())
        .idempotencyKey(order.getIdempotencyKey())
        .orderedSub(order.getOrderedSub())
        .productId(order.getProductId())
        .quantity(order.getQuantity())
        .isDuplicated(isDuplicated)
        .build();
  }
}

