package com.memecommerce.order.port.snapshot;

import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OrderSnapshot {
  private final String id;
  private final String idempotencyKey;
  private final BigDecimal price;
  private final String productId;
  private final Long productQty;
  private final String status;

  public static OrderSnapshot of(
      String id, String idempotencyKey, BigDecimal price,
      String productId, Long productQty, String status){
    return OrderSnapshot.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .price(price)
        .productId(productId)
        .productQty(productQty)
        .status(status)
        .build();
  }

  public static OrderSnapshot from(Order order){
    return OrderSnapshot.builder()
        .id(order.getId())
        .idempotencyKey(order.getIdempotencyKey())
        .price(order.getPrice())
        .productId(order.getProductId())
        .productQty(order.getQuantity())
        .status(order.getStatus().getCode())
        .build();
  }
}
