package com.memecommerce.memeemoji.enetitlement.infra.ddb.outbox;

import lombok.Builder;
import java.time.Instant;

public class MemeEmojiEntitlementOutbox {
  private final String id;
  private final String type;
  private final String status;
  private final String orderId;
  private final String memeEmojiPackId;
  private final String paymentId;
  private final String userSub;
  private final String purchaseIdempotencyKey;
  private final String payload;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final String lastError;

  @Builder
  private MemeEmojiEntitlementOutbox(
      String id,
      String type,
      String status,
      String orderId,
      String memeEmojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdempotencyKey,
      String payload,
      Instant createdAt,
      Instant updatedAt,
      String lastError) {
    this.id = id;
    this.type = type;
    this.status = status;
    this.orderId = orderId;
    this.memeEmojiPackId = memeEmojiPackId;
    this.paymentId = paymentId;
    this.userSub = userSub;
    this.purchaseIdempotencyKey = purchaseIdempotencyKey;
    this.payload = payload;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.lastError = lastError;
  }

  public String getId() { return id; }

  public String getType() { return type; }

  public String getStatus() { return status; }

  public String getOrderId() { return orderId; }

  public String getMemeEmojiPackId() { return memeEmojiPackId; }

  public String getPaymentId() { return paymentId; }

  public String getUserSub() { return userSub; }

  public String getPurchaseIdempotencyKey() { return purchaseIdempotencyKey; }

  public String getPayload() { return payload; }

  public Instant getCreatedAt() { return createdAt; }

  public Instant getUpdatedAt() { return updatedAt; }

  public String getLastError() { return lastError; }
}
