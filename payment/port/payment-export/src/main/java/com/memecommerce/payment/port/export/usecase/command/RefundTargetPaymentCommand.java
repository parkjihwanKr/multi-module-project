package com.memecommerce.payment.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundTargetPaymentCommand {
  private final String id;
  private final long expectedVer;
  private final String targetType;
  private final String targetId;
  private final String cancelReason;
  private final String idempotencyKey;

  @Builder
  public RefundTargetPaymentCommand(
      String id,
      long expectedVer,
      String targetType,
      String targetId,
      String cancelReason,
      String idempotencyKey) {
    this.id = id;
    this.expectedVer = expectedVer;
    this.targetType = targetType;
    this.targetId = targetId;
    this.cancelReason = cancelReason;
    this.idempotencyKey = idempotencyKey;
  }

  public static RefundTargetPaymentCommand of(
      String id,
      long expectedVer,
      String targetType,
      String targetId,
      String cancelReason,
      String idempotencyKey) {
    return RefundTargetPaymentCommand.builder()
        .id(id)
        .expectedVer(expectedVer)
        .targetType(targetType)
        .targetId(targetId)
        .cancelReason(cancelReason)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
