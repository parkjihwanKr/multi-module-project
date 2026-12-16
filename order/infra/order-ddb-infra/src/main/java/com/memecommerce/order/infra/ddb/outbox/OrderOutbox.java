package com.memecommerce.order.infra.ddb.outbox;

import java.time.Instant;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public final class OrderOutbox {

  /** ORDER_CANCELLED#{orderId} */
  private final String id;

  private final String orderId;
  private final String idempotencyKey;
  private final String targetId;
  private final Long qty;
  private final String orderedSub;
  private final OrderOutboxStatus status;
  private final String nextStatus;
  private final OrderOutboxType type;
  private final String payload;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final String lastError;

  public String getId() {
    return id;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public String getTargetId() {
    return targetId;
  }

  public Long getQty() {
    return qty;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public OrderOutboxStatus getStatus() {
    return status;
  }

  public String getNextStatus() {
    return nextStatus;
  }

  public OrderOutboxType getType() {
    return type;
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

  public String getLastError() {
    return lastError;
  }

  public static String cancelOutboxId(String orderId) {
    return "ORDER_CANCELLED#" + orderId;
  }

  public static final class Builder {
    private String id;
    private String orderId;
    private String idempotencyKey;
    private String targetId;
    private Long qty;
    private String orderedSub;
    private OrderOutboxStatus status;
    private String nextStatus;
    private OrderOutboxType type;
    private String payload;
    private Instant createdAt;
    private Instant updatedAt;
    private String lastError;

    public Builder() {}

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder orderId(String v) {
      this.orderId = v;
      return this;
    }

    public Builder idempotencyKey(String v) {
      this.idempotencyKey = v;
      return this;
    }

    public Builder targetId(String v) {
      this.targetId = v;
      return this;
    }

    public Builder qty(Long v) {
      this.qty = v;
      return this;
    }

    public Builder orderedSub(String v) {
      this.orderedSub = v;
      return this;
    }

    public Builder status(OrderOutboxStatus v) {
      this.status = v;
      return this;
    }

    public Builder nextStatus(String v) {
      this.nextStatus = v;
      return this;
    }

    public Builder type(OrderOutboxType v) {
      this.type = v;
      return this;
    }

    public Builder payload(String v) {
      this.payload = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder lastError(String v) {
      this.lastError = v;
      return this;
    }

    public static Builder builder() {
      return new Builder();
    }

    public OrderOutbox build() {
      return new OrderOutbox(
          id,
          orderId,
          idempotencyKey,
          targetId,
          qty,
          orderedSub,
          status,
          nextStatus,
          type,
          payload,
          createdAt,
          updatedAt,
          lastError);
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
        .qty(qty)
        .orderedSub(orderedSub)
        .status(status)
        .nextStatus(nextStatus)
        .type(type)
        .payload(payload)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .lastError(lastError);
  }
}
