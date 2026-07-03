package com.memecommerce.order.port.export.snapshot;

import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderSnapshot {
  private final String id;
  private final String orderType;
  private final String idempotencyKey;
  private final BigDecimal price;
  private final String targetId;
  private final Long productQty;
  private final String status;
  private final String orderedSub;

  @Builder
  private OrderSnapshot(String id, String orderType, String idempotencyKey, BigDecimal price,
      String targetId, Long productQty, String status, String orderedSub) {
    this.id = id;
    this.orderType = orderType;
    this.idempotencyKey = idempotencyKey;
    this.price = price;
    this.targetId = targetId;
    this.productQty = productQty;
    this.status = status;
    this.orderedSub = orderedSub;
  }

  public static OrderSnapshot of(
      String id, String orderType, String idempotencyKey, BigDecimal price,
      String targetId, Long productQty, String status, String orderedSub){
    return OrderSnapshot.builder()
        .id(id)
        .orderType(orderType)
        .idempotencyKey(idempotencyKey)
        .price(price)
        .targetId(targetId)
        .productQty(productQty)
        .status(status)
        .orderedSub(orderedSub)
        .build();
  }

  public static OrderSnapshot from(Order order){
    return OrderSnapshot.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .idempotencyKey(order.getIdempotencyKey())
        .price(order.getPrice())
        .targetId(order.getTargetId())
        .productQty(order.getQuantity())
        .status(order.getStatus().getCode())
        .orderedSub(order.getOrderedSub())
        .build();
  }
}
