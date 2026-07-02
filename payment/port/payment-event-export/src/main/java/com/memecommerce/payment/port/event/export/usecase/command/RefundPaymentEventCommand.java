package com.memecommerce.payment.port.event.export.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;

public final class RefundPaymentEventCommand {
  private final String orderId;
  private final String targetId;
  private final String idempotencyKey;
  private final String orderedSub;
  private final String reasonCode;

  private RefundPaymentEventCommand(
      String orderId, String targetId, String idempotencyKey, String orderedSub, String reasonCode) {
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("targetId", targetId);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    ValidationAssert.requireNonBlank("reasonCode", reasonCode);
    this.orderId = orderId;
    this.targetId = targetId;
    this.idempotencyKey = idempotencyKey;
    this.orderedSub = orderedSub;
    this.reasonCode = reasonCode;
  }

  public static RefundPaymentEventCommand of(
      String orderId, String targetId, String idempotencyKey, String orderedSub, String reasonCode) {
    return new RefundPaymentEventCommand(orderId, targetId, idempotencyKey, orderedSub, reasonCode);
  }

  public String getOrderId() {
    return orderId;
  }

  public String getTargetId() {
    return targetId;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public String getReasonCode() {
    return reasonCode;
  }
}
