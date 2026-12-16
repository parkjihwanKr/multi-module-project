package com.memecommerce.product.infra.ddb.outbox;

import com.memecommerce.product.domain.exception.ProductCustomException;
import java.time.Instant;
import java.util.Objects;

public final class ProductOutbox {
  public static final String STATUS_PENDING = "PENDING";
  public static final int INITIAL_RETRY_COUNT = 0;

  private final String id;
  private final String eventType;
  private final String productId;
  private final String userSub;
  private final String productName;
  private final String ownerNickname;
  private final String status;
  private final int retryCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private ProductOutbox(
      String id,
      String eventType,
      String productId,
      String userSub,
      String productName,
      String ownerNickname,
      String status,
      int retryCount,
      Instant createdAt,
      Instant updatedAt) {
    this.id = requireText("id", id);
    this.eventType = requireText("eventType", eventType);
    this.productId = requireText("productId", productId);
    this.userSub = requireText("userSub", userSub);
    this.productName = requireText("productName", productName);
    this.ownerNickname = requireText("ownerNickname", ownerNickname);
    this.status = requireText("status", status);
    this.retryCount = retryCount;
    this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
  }

  public static ProductOutbox pending(
      String id,
      String eventType,
      String productId,
      String userSub,
      String productName,
      String ownerNickname,
      Instant now) {
    return new ProductOutbox(
        id,
        eventType,
        productId,
        userSub,
        productName,
        ownerNickname,
        STATUS_PENDING,
        INITIAL_RETRY_COUNT,
        now,
        now);
  }

  public String getId() {
    return id;
  }

  public String getEventType() {
    return eventType;
  }

  public String getProductId() {
    return productId;
  }

  public String getUserSub() {
    return userSub;
  }

  public String getProductName() {
    return productName;
  }

  public String getOwnerNickname() {
    return ownerNickname;
  }

  public String getStatus() {
    return status;
  }

  public int getRetryCount() {
    return retryCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw ProductCustomException.invalidArgument(fieldName + " must not be blank");
    }
    return value;
  }
}
