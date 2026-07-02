package com.memecommerce.reservation.infra.outbox;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;

public final class InventoryReservationOutbox {
  private final String id;
  private final String type;
  private final String status;
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long quantity;
  private final String payload;
  private final Instant createdAt;
  private final Instant updatedAt;

  private InventoryReservationOutbox(
      String id,
      String type,
      String status,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String payload,
      Instant createdAt,
      Instant updatedAt) {
    ValidationAssert.requireNonBlank("id", id);
    ValidationAssert.requireNonBlank("type", type);
    ValidationAssert.requireNonBlank("status", status);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("payload", payload);
    ValidationAssert.requireNonNull("createdAt", createdAt);
    ValidationAssert.requireNonNull("updatedAt", updatedAt);
    this.id = id;
    this.type = type;
    this.status = status;
    this.orderId = orderId;
    this.productId = productId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.quantity = quantity;
    this.payload = payload;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static InventoryReservationOutbox of(
      String id,
      String type,
      String status,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String payload,
      Instant now) {
    return new InventoryReservationOutbox(
        id, type, status, orderId, productId, orderedSub, idempotencyKey, quantity, payload, now, now);
  }

  public String getId() {
    return id;
  }

  public String getType() {
    return type;
  }

  public String getStatus() {
    return status;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getProductId() {
    return productId;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public long getQuantity() {
    return quantity;
  }

  public String getPayload() {
    return payload;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
