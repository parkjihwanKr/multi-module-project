package com.memecommerce.order.port.usecase.txn.result;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchTxnResult {
  private final String orderId;
  private final String idempotencyKey;
  private final Instant expiresAt;
  private final String productId;
  private final Long quantity;
  private final String orderStatus;

  public static PatchTxnResult of(
      String orderId, String idempotencyKey, long expiresAtMillis,
      String productId, Long newQty, String orderStatus){
    return PatchTxnResult.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .expiresAt(Instant.ofEpochMilli(expiresAtMillis))
        .productId(productId)
        .quantity(newQty)
        .orderStatus(orderStatus)
        .build();
  }

  public static PatchTxnResult of(
      String orderId, String idempotencyKey,
      String productId, Long newQty, String orderStatus) {
    return PatchTxnResult.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .quantity(newQty)
        .orderStatus(orderStatus)
        .build();
  }
}
