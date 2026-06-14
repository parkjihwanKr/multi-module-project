package com.memecommerce.order.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmPaymentFailureCompensationCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final String targetId;
  private final String orderedSub;
  private final String failureReason;

  @Builder
  private ConfirmPaymentFailureCompensationCommand(
      String orderId,
      String idempotencyKey,
      String targetId,
      String orderedSub,
      String failureReason) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.failureReason =
        failureReason == null || failureReason.isBlank() ? "unknown" : failureReason;
  }

  public static ConfirmPaymentFailureCompensationCommand of(
      String orderId,
      String idempotencyKey,
      String targetId,
      String orderedSub,
      String failureReason) {
    return ConfirmPaymentFailureCompensationCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
        .orderedSub(orderedSub)
        .failureReason(failureReason)
        .build();
  }
}
