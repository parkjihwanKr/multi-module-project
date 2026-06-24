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
  private final String productId;
  private final String idempotencyKey;
  private final Long expectedVer;
  private final String reasonCode;

  public RefundSyncOrderCommand(
      String sub,
      String orderId,
      String productId,
      String idempotencyKey,
      Long expectedVer,
      String reasonCode) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("reasonCode", reasonCode);

    this.sub = sub;
    this.orderId = orderId;
    this.productId = productId;
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.expectedVer = expectedVer;
    this.reasonCode = reasonCode;
  }

  public static RefundSyncOrderCommand of(
      String sub,
      String orderId,
      String productId,
      String idempotencyKey,
      String reasonCode) {
    return of(sub, orderId, productId, idempotencyKey, null, reasonCode);
  }

  public static RefundSyncOrderCommand of(
      String sub,
      String orderId,
      String productId,
      String idempotencyKey,
      Long expectedVer,
      String reasonCode) {
    return RefundSyncOrderCommand.builder()
        .sub(sub)
        .orderId(orderId)
        .productId(productId)
        .idempotencyKey(idempotencyKey)
        .expectedVer(expectedVer)
        .reasonCode(reasonCode)
        .build();
  }
}
