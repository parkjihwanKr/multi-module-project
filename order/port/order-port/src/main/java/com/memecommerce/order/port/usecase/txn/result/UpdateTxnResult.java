package com.memecommerce.order.port.usecase.txn.result;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateTxnResult {
  private final String orderId;
  private final String idempotencyKey;
  private final Instant expiresAt;
  private final String productId;
  private final Long quantity;
  private final String orderStatus;

  public static UpdateTxnResult of(
      String orderId, String idempotencyKey, long expiresAtMillis,
      String productId, Long newQty, String orderStatus){
    return UpdateTxnResult.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .expiresAt(Instant.ofEpochMilli(expiresAtMillis))
        .productId(productId)
        .quantity(newQty)
        .orderStatus(orderStatus)
        .build();
  }
}
