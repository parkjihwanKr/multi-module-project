package com.memecommerce.event.infra.export.event.outbox;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;

public final class InventoryOutbox {
  private final String id;
  private final String type;
  private final String status;
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long quantity;
  private final String inventoryAction;
  private final long appliedDelta;
  private final boolean inventoryRollbackFailed;
  private final boolean holdRollbackFailed;
  private final String payload;
  private final Instant createdAt;
  private final Instant updatedAt;

  private InventoryOutbox(
      String id,
      String type,
      String status,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String inventoryAction,
      long appliedDelta,
      boolean inventoryRollbackFailed,
      boolean holdRollbackFailed,
      String payload,
      Instant createdAt,
      Instant updatedAt) {
    ValidationAssert.requireNonBlank("id", id);
    ValidationAssert.requireNonBlank("type", type);
    ValidationAssert.requireNonBlank("status", status);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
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
    this.inventoryAction = inventoryAction;
    this.appliedDelta = appliedDelta;
    this.inventoryRollbackFailed = inventoryRollbackFailed;
    this.holdRollbackFailed = holdRollbackFailed;
    this.payload = payload;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static InventoryOutbox of(
      String id,
      String type,
      String status,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String inventoryAction,
      long appliedDelta,
      boolean inventoryRollbackFailed,
      boolean holdRollbackFailed,
      String payload,
      Instant now) {
    return new InventoryOutbox(
        id,
        type,
        status,
        orderId,
        productId,
        orderedSub,
        idempotencyKey,
        quantity,
        inventoryAction,
        appliedDelta,
        inventoryRollbackFailed,
        holdRollbackFailed,
        payload,
        now,
        now);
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

  public String getInventoryAction() {
    return inventoryAction;
  }

  public long getAppliedDelta() {
    return appliedDelta;
  }

  public boolean isInventoryRollbackFailed() {
    return inventoryRollbackFailed;
  }

  public boolean isHoldRollbackFailed() {
    return holdRollbackFailed;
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
