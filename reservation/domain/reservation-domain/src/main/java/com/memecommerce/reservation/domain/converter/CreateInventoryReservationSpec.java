package com.memecommerce.reservation.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import java.time.Duration;
import lombok.Getter;

@Getter
public final class CreateInventoryReservationSpec {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String orderedSub;
  private final String idempotencyKey;
  private final Duration holdTtl;

  private CreateInventoryReservationSpec(
      String orderId, String productId, Long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl
  ) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.holdTtl = holdTtl;
    validate();
  }

  public static CreateInventoryReservationSpec of(
      String orderId, String productId, Long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl) {
    return new CreateInventoryReservationSpec(
        orderId, productId, quantity, orderedSub, idempotencyKey, holdTtl);
  }

  private void validate() {
    DomainAssert.requireNonBlank(orderId, "orderId");
    DomainAssert.requireNonBlank(productId, "productId");
    DomainAssert.requireNonBlank(orderedSub, "orderedSub");
    DomainAssert.requireNonBlank(idempotencyKey, "idempotencyKey");
    if (quantity == null || quantity <= 0)
      throw new IllegalArgumentException("quantity must be positive");
    if (holdTtl == null || holdTtl.isZero() || holdTtl.isNegative())
      throw new IllegalArgumentException("holdTtl must be positive");
  }
}
