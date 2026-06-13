package com.memecommerce.commerce.catalog.outbox.domain.entity;

import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogEventType;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.outbox.contract.id.CommerceCatalogOutboxId;
import java.util.Objects;
import java.util.UUID;

public final class CommerceCatalogOutbox {
  private final String id;
  private final CommerceCatalogSourceType sourceType;
  private final String sourceId;
  private final CommerceCatalogEventType eventType;
  private final String payload;
  private final CommerceCatalogOutboxStatus status;
  private final Long retryCount;
  private final String createdAt;
  private final String updatedAt;
  private final String availableAt;
  private final String processedAt;
  private final String failedReason;

  private CommerceCatalogOutbox(Builder builder) {
    this.id = requireText("id", builder.id);
    this.sourceType = requireObject("sourceType", builder.sourceType);
    this.sourceId = requireText("sourceId", builder.sourceId);
    this.eventType = requireObject("eventType", builder.eventType);
    this.payload = requireText("payload", builder.payload);
    this.status = requireObject("status", builder.status);
    this.retryCount = normalizeRetryCount(builder.retryCount);
    this.createdAt = requireText("createdAt", builder.createdAt);
    this.updatedAt = normalizeBlankToNull(builder.updatedAt);
    this.availableAt = requireText("availableAt", builder.availableAt);
    this.processedAt = normalizeBlankToNull(builder.processedAt);
    this.failedReason = normalizeBlankToNull(builder.failedReason);
  }

  public static CommerceCatalogOutbox createPending(
      String id,
      CommerceCatalogSourceType sourceType,
      String sourceId,
      CommerceCatalogEventType eventType,
      String payload,
      String createdAt
  ) {
    return builder()
        .id(id)
        .sourceType(sourceType)
        .sourceId(sourceId)
        .eventType(eventType)
        .payload(payload)
        .status(CommerceCatalogOutboxStatus.PENDING)
        .retryCount(0L)
        .createdAt(createdAt)
        .updatedAt(createdAt)
        .availableAt(createdAt)
        .build();
  }

  public static CommerceCatalogOutbox restore(
      String id,
      CommerceCatalogSourceType sourceType,
      String sourceId,
      CommerceCatalogEventType eventType,
      String payload,
      CommerceCatalogOutboxStatus status,
      Long retryCount,
      String createdAt,
      String updatedAt,
      String availableAt,
      String processedAt,
      String failedReason
  ) {
    return builder()
        .id(id)
        .sourceType(sourceType)
        .sourceId(sourceId)
        .eventType(eventType)
        .payload(payload)
        .status(status)
        .retryCount(retryCount)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .availableAt(availableAt)
        .processedAt(processedAt)
        .failedReason(failedReason)
        .build();
  }

  public CommerceCatalogOutbox markProcessing(String updatedAt) {
    assertPendingOrFailed();

    return toBuilder()
        .status(CommerceCatalogOutboxStatus.PROCESSING)
        .updatedAt(updatedAt)
        .failedReason(null)
        .build();
  }

  public CommerceCatalogOutbox markProcessed(String processedAt) {
    return toBuilder()
        .status(CommerceCatalogOutboxStatus.PROCESSED)
        .updatedAt(processedAt)
        .processedAt(processedAt)
        .failedReason(null)
        .build();
  }

  public CommerceCatalogOutbox scheduleRetry(String failedReason, String updatedAt, String nextAvailableAt) {
    return toBuilder()
        .status(CommerceCatalogOutboxStatus.PENDING)
        .retryCount(this.retryCount + 1)
        .updatedAt(updatedAt)
        .availableAt(nextAvailableAt)
        .failedReason(failedReason)
        .build();
  }

  public CommerceCatalogOutbox markFailed(String failedReason, String updatedAt) {
    return toBuilder()
        .status(CommerceCatalogOutboxStatus.FAILED)
        .retryCount(this.retryCount + 1)
        .updatedAt(updatedAt)
        .failedReason(failedReason)
        .build();
  }

  public boolean canRetry(long maxRetryCount) {
    return retryCount < maxRetryCount && status != CommerceCatalogOutboxStatus.PROCESSED;
  }

  private void assertPendingOrFailed() {
    if (status == CommerceCatalogOutboxStatus.PENDING || status == CommerceCatalogOutboxStatus.FAILED) {
      return;
    }

    throw new IllegalStateException("처리 대기 또는 실패 상태의 CommerceCatalogOutbox만 처리 상태로 변경할 수 있습니다.");
  }

  public static String generateId() {
    return CommerceCatalogOutboxId.from(generate()).getValue();
  }

  private static String generate() {
    return UUID.randomUUID().toString();
  }

  private Builder toBuilder() {
    return builder()
        .id(id)
        .sourceType(sourceType)
        .sourceId(sourceId)
        .eventType(eventType)
        .payload(payload)
        .status(status)
        .retryCount(retryCount)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .availableAt(availableAt)
        .processedAt(processedAt)
        .failedReason(failedReason);
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getId() {
    return id;
  }

  public CommerceCatalogSourceType getSourceType() {
    return sourceType;
  }

  public String getSourceId() {
    return sourceId;
  }

  public CommerceCatalogEventType getEventType() {
    return eventType;
  }

  public String getPayload() {
    return payload;
  }

  public CommerceCatalogOutboxStatus getStatus() {
    return status;
  }

  public Long getRetryCount() {
    return retryCount;
  }

  public String getCreatedAt() {
    return createdAt;
  }

  public String getUpdatedAt() {
    return updatedAt;
  }

  public String getAvailableAt() {
    return availableAt;
  }

  public String getProcessedAt() {
    return processedAt;
  }

  public String getFailedReason() {
    return failedReason;
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + "은(는) 필수입니다.");
    }

    return value;
  }

  private static <T> T requireObject(String fieldName, T value) {
    return Objects.requireNonNull(value, fieldName + "은(는) 필수입니다.");
  }

  private static Long normalizeRetryCount(Long retryCount) {
    if (retryCount == null) {
      return 0L;
    }

    if (retryCount < 0) {
      throw new IllegalArgumentException("retryCount는 0 이상이어야 합니다.");
    }

    return retryCount;
  }

  private static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  public static final class Builder {
    private String id;
    private CommerceCatalogSourceType sourceType;
    private String sourceId;
    private CommerceCatalogEventType eventType;
    private String payload;
    private CommerceCatalogOutboxStatus status;
    private Long retryCount;
    private String createdAt;
    private String updatedAt;
    private String availableAt;
    private String processedAt;
    private String failedReason;

    private Builder() {
    }

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder sourceType(CommerceCatalogSourceType sourceType) {
      this.sourceType = sourceType;
      return this;
    }

    public Builder sourceId(String sourceId) {
      this.sourceId = sourceId;
      return this;
    }

    public Builder eventType(CommerceCatalogEventType eventType) {
      this.eventType = eventType;
      return this;
    }

    public Builder payload(String payload) {
      this.payload = payload;
      return this;
    }

    public Builder status(CommerceCatalogOutboxStatus status) {
      this.status = status;
      return this;
    }

    public Builder retryCount(Long retryCount) {
      this.retryCount = retryCount;
      return this;
    }

    public Builder createdAt(String createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(String updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder availableAt(String availableAt) {
      this.availableAt = availableAt;
      return this;
    }

    public Builder processedAt(String processedAt) {
      this.processedAt = processedAt;
      return this;
    }

    public Builder failedReason(String failedReason) {
      this.failedReason = failedReason;
      return this;
    }

    public CommerceCatalogOutbox build() {
      return new CommerceCatalogOutbox(this);
    }
  }
}
