package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.contract.support.OrderContractAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CancelOrderRequest {
  private final String orderedSub;
  private final String id;
  private final String targetType;
  private final String targetId;
  private final String idempotencyKey;
  private final String reason;
  private final String reasonCode;

  @Builder
  private CancelOrderRequest(
      String orderedSub,
      String id,
      String targetType,
      String targetId,
      String idempotencyKey,
      String reason,
      String reasonCode) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.targetType = OrderContractAssert.normalizeType("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.idempotencyKey = idempotencyKey;
    this.reason = reason;
    this.reasonCode = reasonCode;
  }

  public static CancelOrderRequest of(
      String orderedSub,
      String id,
      String targetType,
      String targetId,
      String idempotencyKey,
      String reason,
      String reasonCode) {
    return new CancelOrderRequest(
        orderedSub, id, targetType, targetId, idempotencyKey, reason, reasonCode);
  }
}
