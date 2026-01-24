package com.memecommerce.order.port.usecase.general.result;

import com.memecommerce.order.port.usecase.txn.result.PrepareTxnResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderResult {
  private final String orderId;
  private final String idempotencyKey;
  private final Instant expiresAt;
  private final boolean duplicated;

  public static PrepareOrderResult from(
      PrepareTxnResult prepareTxnResult, boolean isDuplicated){
    return PrepareOrderResult.builder()
        .orderId(prepareTxnResult.getOrderId())
        .idempotencyKey(prepareTxnResult.getIdempotencyKey())
        .expiresAt(prepareTxnResult.getExpiresAt())
        .duplicated(isDuplicated)
        .build();
  }
}
