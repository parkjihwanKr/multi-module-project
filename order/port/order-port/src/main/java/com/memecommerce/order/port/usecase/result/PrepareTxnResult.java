package com.memecommerce.order.port.usecase.result;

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
}
