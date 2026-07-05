package com.memecommerce.promotion.infra.ddb.outbox;

import com.memecommerce.promotion.infra.ddb.schema.PromotionOutboxDdbSchema;
import java.time.Instant;

public final class PromotionOutbox {
  private final String id;
  private final PromotionOutboxType type;
  private final PromotionOutboxStatus status;
  private final String orderId;
  private final String promotionId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long quantity;
  private final String payload;
  private final Instant createdAt;
  private final Instant updatedAt;

  private PromotionOutbox(
      String id, PromotionOutboxType type, PromotionOutboxStatus status, String orderId, String promotionId,
      String orderedSub, String idempotencyKey, long quantity, String payload, Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.type = type;
    this.status = status;
    this.orderId = orderId;
    this.promotionId = promotionId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.quantity = quantity;
    this.payload = payload;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static PromotionOutbox prepare(
      String orderId,
      String promotionId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String payload,
      Instant now) {
    return of(
        prepareOutboxId(orderId),
        PromotionOutboxDdbSchema.TYPE_PROMOTION_PREPARE,
        PromotionOutboxDdbSchema.STATUS_PENDING,
        orderId,
        promotionId,
        orderedSub,
        idempotencyKey,
        quantity,
        payload,
        now);
  }

  public static PromotionOutbox of(
      String id,
      String type,
      String status,
      String orderId,
      String promotionId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String payload,
      Instant now) {
    return new PromotionOutbox(
        id,
        PromotionOutboxType.from(type),
        PromotionOutboxStatus.from(status),
        orderId,
        promotionId,
        orderedSub,
        idempotencyKey,
        quantity,
        payload,
        now,
        now);
  }

  public static String prepareOutboxId(String orderId) {
    return PromotionOutboxDdbSchema.TYPE_PROMOTION_PREPARE + "#" + orderId;
  }

  public String getId() {
    return id;
  }

  public PromotionOutboxType getType() {
    return type;
  }

  public PromotionOutboxStatus getStatus() {
    return status;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getPromotionId() {
    return promotionId;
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
