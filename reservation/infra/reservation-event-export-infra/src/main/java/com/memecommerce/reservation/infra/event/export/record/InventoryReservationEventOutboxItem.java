package com.memecommerce.reservation.infra.event.export.record;

import java.time.Instant;

public record InventoryReservationEventOutboxItem(
    String id,
    String type,
    String orderId,
    String productId,
    String orderedSub,
    String idempotencyKey,
    long quantity,
    String payload,
    Instant createdAt) {
  public InventoryReservationEventOutboxItem {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("id is required");
    }
    if (type == null || type.isBlank()) {
      throw new IllegalArgumentException("type is required");
    }
    if (orderId == null || orderId.isBlank()) {
      throw new IllegalArgumentException("orderId is required");
    }
    if (idempotencyKey == null || idempotencyKey.isBlank()) {
      throw new IllegalArgumentException("idempotencyKey is required");
    }
    if (quantity <= 0L) {
      throw new IllegalArgumentException("quantity must be positive");
    }
    if (payload == null || payload.isBlank()) {
      throw new IllegalArgumentException("payload is required");
    }
    if (createdAt == null) {
      throw new IllegalArgumentException("createdAt is required");
    }
  }
}
