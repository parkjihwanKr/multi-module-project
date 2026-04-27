package com.memecommerce.order.port.usecase.outbox.result;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConsumeOrderOutboxMessageResult {
  private final String outboxId;
  private final String orderId;
  private final String productId;
  private final String type;
  private final String idempotencyKey;
  private final String orderedSub;
  private final Long reservedQty;
  private final String inventoryAction;
  private final long appliedDelta;
  private final boolean invRollbackFailed;
  private final boolean holdRollbackFailed;
  public static ConsumeOrderOutboxMessageResult of(
      String outboxId, String orderId, String productId){
    return ConsumeOrderOutboxMessageResult.builder()
        .outboxId(outboxId)
        .orderId(orderId)
        .productId(productId)
        .build();
  }

  public static ConsumeOrderOutboxMessageResult of(
      String outboxId, String orderId, String productId, String type){
    return ConsumeOrderOutboxMessageResult.builder()
        .outboxId(outboxId)
        .orderId(orderId)
        .productId(productId)
        .type(type)
        .build();
  }
}
