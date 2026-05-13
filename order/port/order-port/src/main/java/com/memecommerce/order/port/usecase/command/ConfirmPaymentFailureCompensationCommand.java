package com.memecommerce.order.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmPaymentFailureCompensationCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final String productId;
  private final String orderedSub;
  private final String failureReason;

  @Builder
  private ConfirmPaymentFailureCompensationCommand(
      String orderId,
      String idempotencyKey,
      String productId,
      String orderedSub,
      String failureReason) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.failureReason =
        failureReason == null || failureReason.isBlank() ? "unknown" : failureReason;
  }

  public static ConfirmPaymentFailureCompensationCommand of(
      String orderId,
      String idempotencyKey,
      String productId,
      String orderedSub,
      String failureReason) {
    return ConfirmPaymentFailureCompensationCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .orderedSub(orderedSub)
        .failureReason(failureReason)
        .build();
  }
}
