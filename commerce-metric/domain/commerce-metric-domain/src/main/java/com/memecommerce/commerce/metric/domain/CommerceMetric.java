package com.memecommerce.commerce.metric.domain;

import java.time.Instant;

public final class CommerceMetric {
  private final String id;
  private final String targetId;
  private final CommerceMetricType targetType;
  private final Long viewCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private CommerceMetric(Builder builder) {
    this.id = builder.id;
    this.targetId = builder.targetId;
    this.targetType = builder.targetType;
    this.viewCount = builder.viewCount;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static String idOf(CommerceMetricType targetType, String targetId) {
    if (targetType == null || targetId == null || targetId.isBlank()) {
      return null;
    }
    return targetType.name() + "#" + targetId;
  }

  public String getId() {
    return id;
  }

  public String getTargetId() {
    return targetId;
  }

  public CommerceMetricType getTargetType() {
    return targetType;
  }

  public Long getViewCount() {
    return viewCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public static final class Builder {
    private String id;
    private String targetId;
    private CommerceMetricType targetType;
    private Long viewCount;
    private Instant createdAt;
    private Instant updatedAt;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder targetId(String targetId) {
      this.targetId = targetId;
      return this;
    }

    public Builder targetType(CommerceMetricType targetType) {
      this.targetType = targetType;
      return this;
    }

    public Builder viewCount(Long viewCount) {
      this.viewCount = viewCount;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public CommerceMetric build() {
      return new CommerceMetric(this);
    }
  }
}
