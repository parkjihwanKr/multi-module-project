package com.memecommerce.order.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OrderSnapshot {
  private final String id;
  private final String idempotencyKey;
  private final String productId;
  private final Long productQty;

  public static OrderSnapshot of(
      String id, String idempotencyKey, String productId, Long productQty){
    return OrderSnapshot.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .productQty(productQty)
        .build();
  }
}
