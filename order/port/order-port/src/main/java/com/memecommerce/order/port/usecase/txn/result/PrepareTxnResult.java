package com.memecommerce.order.port.usecase.txn.result;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareTxnResult {
  private final String orderId;
  private final String idempotencyKey;
  private final Instant expiresAt;
  private final boolean duplicated;

  public static PrepareTxnResult of(
      String orderId, String idempotencyKey, Instant expiresAt, boolean duplicated) {
    return PrepareTxnResult.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .expiresAt(expiresAt)
        .duplicated(duplicated)
        .build();
  }
}
