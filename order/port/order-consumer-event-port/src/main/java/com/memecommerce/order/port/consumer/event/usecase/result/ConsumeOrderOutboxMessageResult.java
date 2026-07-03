package com.memecommerce.order.port.consumer.event.usecase.result;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConsumeOrderOutboxMessageResult {
  private final String outboxId;
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final String type;
  private final String nextStatus;
  private final String idempotencyKey;
  private final String orderedSub;
  private final String reasonCode;
  private final Long reservedQty;
  private final String inventoryAction;
  private final long appliedDelta;
  private final boolean invRollbackFailed;
  private final boolean holdRollbackFailed;
}
