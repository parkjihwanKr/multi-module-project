package com.memecommerce.order.port.usecase.txn.result;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelTxnResult {
  private final String orderId;
  private final String idempotencyKey;
  private final Instant expiresAt;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String orderStatus;
  private final boolean duplicated;
  private final Instant cancelledAt;
  private final String cancelReason;
}
