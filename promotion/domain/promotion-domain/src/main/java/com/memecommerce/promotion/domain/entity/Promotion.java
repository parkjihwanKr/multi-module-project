package com.memecommerce.promotion.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

public final class Promotion {

  private final String id;
  private final PromotionTargetType targetType;
  private final String targetId;
  private final String targetStatus;
  private final Instant targetSaleStartAt;
  private final Instant targetSaleEndAt;
  private final String userSub;
  private final PromotionType type;
  private final PromotionStatus status;
  private final PromotionStatus previousStatus;
  private final PromotionCancelReason cancelReason;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Long beforePromotionViewCount;
  private final Long beforePromotionOrderCount;
  private final Long afterPromotionViewCount;
  private final Long afterPromotionOrderCount;
  private final Instant performanceStartedAt;
  private final Instant performanceEndedAt;
  private final Instant startAt;
  private final Instant endAt;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant deletedAt;
  private final Long ver;

  public Promotion(
      String id,
      PromotionTargetType targetType,
      String targetId,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      String userSub,
      PromotionType type,
      PromotionStatus status,
      PromotionStatus previousStatus,
      PromotionCancelReason cancelReason,
      String title,
      String description,
      BigDecimal promotionFee,
      Long beforePromotionViewCount,
      Long beforePromotionOrderCount,
      Long afterPromotionViewCount,
      Long afterPromotionOrderCount,
      Instant performanceStartedAt,
      Instant performanceEndedAt,
      Instant startAt,
      Instant endAt,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt,
      Long ver
  ) {
    this.id = id;
    this.targetType = targetType;
    this.targetId = targetId;
    this.targetStatus = targetStatus;
    this.targetSaleStartAt = targetSaleStartAt;
    this.targetSaleEndAt = targetSaleEndAt;
    this.userSub = userSub;
    this.type = type;
    this.status = status;
    this.previousStatus = previousStatus;
    this.cancelReason = cancelReason;
    this.title = title;
    this.description = description;
    this.promotionFee = promotionFee;
    this.beforePromotionViewCount = beforePromotionViewCount;
    this.beforePromotionOrderCount = beforePromotionOrderCount;
    this.afterPromotionViewCount = afterPromotionViewCount;
    this.afterPromotionOrderCount = afterPromotionOrderCount;
    this.performanceStartedAt = performanceStartedAt;
    this.performanceEndedAt = performanceEndedAt;
    this.startAt = startAt;
    this.endAt = endAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.deletedAt = deletedAt;
    this.ver = ver;
  }

  public String getId() { return id; }

  public PromotionTargetType getTargetType() {
    return targetType == null ? PromotionTargetType.PRODUCT : targetType;
  }

  public String getTargetId() {
    return targetId;
  }

  public String getTargetStatus() { return targetStatus; }
  public Instant getTargetSaleStartAt() { return targetSaleStartAt; }
  public Instant getTargetSaleEndAt() { return targetSaleEndAt; }

  public String getUserSub() { return userSub; }
  public PromotionType getType() { return type; }
  public PromotionStatus getStatus() { return status; }
  public PromotionStatus getPreviousStatus() { return previousStatus; }
  public PromotionCancelReason getCancelReason() { return cancelReason; }
  public String getTitle() { return title; }
  public String getDescription() { return description; }
  public BigDecimal getPromotionFee() { return promotionFee; }
  public Long getBeforePromotionViewCount() { return beforePromotionViewCount; }
  public Long getBeforePromotionOrderCount() { return beforePromotionOrderCount; }
  public Long getAfterPromotionViewCount() { return afterPromotionViewCount; }
  public Long getAfterPromotionOrderCount() { return afterPromotionOrderCount; }
  public Instant getPerformanceStartedAt() { return performanceStartedAt; }
  public Instant getPerformanceEndedAt() { return performanceEndedAt; }
  public Instant getStartAt() { return startAt; }
  public Instant getEndAt() { return endAt; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public Instant getDeletedAt() { return deletedAt; }
  public Long getVer() { return ver; }

  public static Builder builder() { return new Builder(); }

  public static final class Builder {
    private String id;
    private PromotionTargetType targetType;
    private String targetId;
    private String targetStatus;
    private Instant targetSaleStartAt;
    private Instant targetSaleEndAt;
    private String userSub;
    private PromotionType type;
    private PromotionStatus status;
    private PromotionStatus previousStatus;
    private PromotionCancelReason cancelReason;
    private String title;
    private String description;
    private BigDecimal promotionFee;
    private Long beforePromotionViewCount;
    private Long beforePromotionOrderCount;
    private Long afterPromotionViewCount;
    private Long afterPromotionOrderCount;
    private Instant performanceStartedAt;
    private Instant performanceEndedAt;
    private Instant startAt;
    private Instant endAt;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;
    private Long ver;

    public Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder targetType(PromotionTargetType v) { this.targetType = v; return this; }
    public Builder targetId(String v) { this.targetId = v; return this; }
    public Builder targetStatus(String v) { this.targetStatus = v; return this; }
    public Builder targetSaleStartAt(Instant v) { this.targetSaleStartAt = v; return this; }
    public Builder targetSaleEndAt(Instant v) { this.targetSaleEndAt = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder type(PromotionType v) { this.type = v; return this; }
    public Builder status(PromotionStatus v) { this.status = v; return this; }
    public Builder previousStatus(PromotionStatus v) { this.previousStatus = v; return this; }
    public Builder cancelReason(PromotionCancelReason v) { this.cancelReason = v; return this; }
    public Builder title(String v) { this.title = v; return this; }
    public Builder description(String v) { this.description = v; return this; }
    public Builder promotionFee(BigDecimal v) { this.promotionFee = v; return this; }
    public Builder beforePromotionViewCount(Long v) { this.beforePromotionViewCount = v; return this; }
    public Builder beforePromotionOrderCount(Long v) { this.beforePromotionOrderCount = v; return this; }
    public Builder afterPromotionViewCount(Long v) { this.afterPromotionViewCount = v; return this; }
    public Builder afterPromotionOrderCount(Long v) { this.afterPromotionOrderCount = v; return this; }
    public Builder performanceStartedAt(Instant v) { this.performanceStartedAt = v; return this; }
    public Builder performanceEndedAt(Instant v) { this.performanceEndedAt = v; return this; }
    public Builder startAt(Instant v) { this.startAt = v; return this; }
    public Builder endAt(Instant v) { this.endAt = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Promotion build() {
      return new Promotion(
          id,
          targetType,
          targetId,
          targetStatus,
          targetSaleStartAt,
          targetSaleEndAt,
          userSub,
          type,
          status,
          previousStatus,
          cancelReason,
          title,
          description,
          promotionFee,
          beforePromotionViewCount,
          beforePromotionOrderCount,
          afterPromotionViewCount,
          afterPromotionOrderCount,
          performanceStartedAt,
          performanceEndedAt,
          startAt,
          endAt,
          createdAt,
          updatedAt,
          deletedAt,
          ver
      );
    }
  }
}
