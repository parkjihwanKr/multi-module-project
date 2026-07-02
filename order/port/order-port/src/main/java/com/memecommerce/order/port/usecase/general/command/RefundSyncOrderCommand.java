package com.memecommerce.order.port.usecase.general.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundSyncOrderCommand {
  private final String sub;
  private final String orderId;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String idempotencyKey;
  private final Long expectedVer;
  private final String reasonCode;

  public RefundSyncOrderCommand(
      String sub,
      String orderId,
      String targetType,
      String targetId,
      Long quantity,
      String idempotencyKey,
      Long expectedVer,
      String reasonCode) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("targetType", targetType);
    ValidationAssert.requireNonBlank("targetId", targetId);
    OrderAssert.requirePositiveQuantity("quantity", quantity);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("reasonCode", reasonCode);

    this.sub = sub;
    this.orderId = orderId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.quantity = OrderAssert.requirePositiveQuantity("quantity", quantity);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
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
      String reasonCode) {
    return of(sub, orderId, targetType, targetId, quantity, idempotencyKey, null, reasonCode);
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
