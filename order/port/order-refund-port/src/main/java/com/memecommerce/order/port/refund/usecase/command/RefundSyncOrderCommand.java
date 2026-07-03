package com.memecommerce.order.port.refund.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundSyncOrderCommand {
  private final String sub;
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String idempotencyKey;
  private final Long expectedVer;
  private final String reasonCode;

  @Builder
  public RefundSyncOrderCommand(String sub, String orderId, String targetType, String targetId,
      Long quantity, String idempotencyKey, Long expectedVer, String reasonCode) {
    this.sub = sub;
    this.orderId = orderId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.quantity = quantity;
    this.idempotencyKey = idempotencyKey;
    this.expectedVer = expectedVer;
    this.reasonCode = reasonCode;
  }

  public static RefundSyncOrderCommand of(
      String sub,
      String orderId,
      String targetType,
      String targetId,
      Long quantity,
      String idempotencyKey,
      Long expectedVer,
      String reasonCode) {
    return RefundSyncOrderCommand.builder()
        .sub(sub)
        .orderId(orderId)
        .targetType(targetType)
        .targetId(targetId)
        .quantity(quantity)
        .idempotencyKey(idempotencyKey)
        .expectedVer(expectedVer)
        .reasonCode(reasonCode)
        .build();
  }
}
