package com.memecommerce.order.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.DomainStrings;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CancelOrderRequest {
  private final String orderedSub;
  private final String id;
  private final String productId;
  private final String idempotencyKey;
  private final String reason;
  private final String reasonCode;

  @Builder
  private CancelOrderRequest(
      String orderedSub,
      String id,
      String productId,
      String idempotencyKey,
      String reason,
      String reasonCode) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.reason = DomainStrings.trimToNull(reason);
    this.reasonCode = DomainStrings.trimToNull(reasonCode);
  }

  public static CancelOrderRequest of(
      String orderedSub,
      String id,
      String productId,
      String idempotencyKey,
      String reason,
      String reasonCode) {
    return new CancelOrderRequest(orderedSub, id, productId, idempotencyKey, reason, reasonCode);
  }
}
