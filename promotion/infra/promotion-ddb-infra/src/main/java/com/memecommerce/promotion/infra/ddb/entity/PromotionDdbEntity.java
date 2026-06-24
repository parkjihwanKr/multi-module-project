package com.memecommerce.promotion.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.infra.ddb.converter.PromotionCancelReasonConverter;
import com.memecommerce.promotion.infra.ddb.converter.PromotionStatusConverter;
import com.memecommerce.promotion.infra.ddb.converter.PromotionTargetTypeConverter;
import com.memecommerce.promotion.infra.ddb.converter.PromotionTypeConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = PromotionDdbEntity.Builder.class)
public final class PromotionDdbEntity {

  public static final String PRODUCT_ID_INDEX = "ProductIdIndex";
  public static final String USER_SUB_CREATED_AT_INDEX = "UserSubCreatedAtIndex";
  public static final String STATUS_START_AT_INDEX = "StatusStartAtIndex";
  public static final String UPDATED_AT_INDEX = "UpdatedAtIndex";

  private final String id;
  private final String productId;
  private final PromotionTargetType targetType;
  private final String targetId;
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

  public PromotionDdbEntity(
      String id,
      String productId,
      PromotionTargetType targetType,
      String targetId,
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
    this.productId = productId;
    this.targetType = targetType;
    this.targetId = targetId;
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

  public static PromotionDdbEntity from(Promotion domain) {
    return Builder.builder()
        .id(domain.getId())
        .productId(domain.getProductId())
        .targetType(domain.getTargetType())
        .targetId(domain.getTargetId())
        .userSub(domain.getUserSub())
        .type(domain.getType())
        .status(domain.getStatus())
        .previousStatus(domain.getPreviousStatus())
        .cancelReason(domain.getCancelReason())
        .title(domain.getTitle())
        .description(domain.getDescription())
        .promotionFee(domain.getPromotionFee())
        .beforePromotionViewCount(domain.getBeforePromotionViewCount())
        .beforePromotionOrderCount(domain.getBeforePromotionOrderCount())
        .afterPromotionViewCount(domain.getAfterPromotionViewCount())
        .afterPromotionOrderCount(domain.getAfterPromotionOrderCount())
        .performanceStartedAt(domain.getPerformanceStartedAt())
        .performanceEndedAt(domain.getPerformanceEndedAt())
        .startAt(domain.getStartAt())
        .endAt(domain.getEndAt())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .deletedAt(domain.getDeletedAt())
        .ver(domain.getVer())
        .build();
  }

  public Promotion toDomain() {
    return Promotion.builder()
        .id(id)
        .productId(productId)
        .targetType(targetType)
        .targetId(targetId)
        .userSub(userSub)
        .type(type)
        .status(status)
        .previousStatus(previousStatus)
        .cancelReason(cancelReason)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .beforePromotionViewCount(beforePromotionViewCount)
        .beforePromotionOrderCount(beforePromotionOrderCount)
        .afterPromotionViewCount(afterPromotionViewCount)
        .afterPromotionOrderCount(afterPromotionOrderCount)
        .performanceStartedAt(performanceStartedAt)
        .performanceEndedAt(performanceEndedAt)
        .startAt(startAt)
        .endAt(endAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .deletedAt(deletedAt)
        .ver(ver)
        .build();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("productId")
  @DynamoDbSecondaryPartitionKey(indexNames = { PRODUCT_ID_INDEX })
  public String getProductId() { return productId; }

  @DynamoDbAttribute("targetType")
  @DynamoDbConvertedBy(PromotionTargetTypeConverter.class)
  public PromotionTargetType getTargetType() {
    return targetType == null ? PromotionTargetType.PRODUCT : targetType;
  }

  @DynamoDbAttribute("targetId")
  public String getTargetId() {
    return targetId == null ? productId : targetId;
  }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { USER_SUB_CREATED_AT_INDEX })
  public String getUserSub() { return userSub; }

  @DynamoDbAttribute("type")
  @DynamoDbConvertedBy(PromotionTypeConverter.class)
  public PromotionType getType() { return type; }

  @DynamoDbAttribute("status")
  @DynamoDbSecondaryPartitionKey(indexNames = { STATUS_START_AT_INDEX, UPDATED_AT_INDEX })
  @DynamoDbConvertedBy(PromotionStatusConverter.class)
  public PromotionStatus getStatus() { return status; }

  @DynamoDbAttribute("previousStatus")
  @DynamoDbConvertedBy(PromotionStatusConverter.class)
  public PromotionStatus getPreviousStatus() { return previousStatus; }

  @DynamoDbAttribute("cancelReason")
  @DynamoDbConvertedBy(PromotionCancelReasonConverter.class)
  public PromotionCancelReason getCancelReason() { return cancelReason; }

  @DynamoDbAttribute("title")
  public String getTitle() { return title; }

  @DynamoDbAttribute("description")
  public String getDescription() { return description; }

  @DynamoDbAttribute("promotionFee")
  public BigDecimal getPromotionFee() { return promotionFee; }

  @DynamoDbAttribute("beforePromotionViewCount")
  public Long getBeforePromotionViewCount() { return beforePromotionViewCount; }

  @DynamoDbAttribute("beforePromotionOrderCount")
  public Long getBeforePromotionOrderCount() { return beforePromotionOrderCount; }

  @DynamoDbAttribute("afterPromotionViewCount")
  public Long getAfterPromotionViewCount() { return afterPromotionViewCount; }

  @DynamoDbAttribute("afterPromotionOrderCount")
  public Long getAfterPromotionOrderCount() { return afterPromotionOrderCount; }

  @DynamoDbAttribute("performanceStartedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getPerformanceStartedAt() { return performanceStartedAt; }

  @DynamoDbAttribute("performanceEndedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getPerformanceEndedAt() { return performanceEndedAt; }

  @DynamoDbAttribute("startAt")
  @DynamoDbSecondarySortKey(indexNames = { STATUS_START_AT_INDEX })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getStartAt() { return startAt; }

  @DynamoDbAttribute("endAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getEndAt() { return endAt; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbSecondarySortKey(indexNames = { USER_SUB_CREATED_AT_INDEX })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbSecondarySortKey(indexNames = { UPDATED_AT_INDEX })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() { return deletedAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  public static final class Builder {
    private String id;
    private String productId;
    private PromotionTargetType targetType;
    private String targetId;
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

    public static Builder builder() { return new Builder(); }

    public Builder id(String v) { this.id = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder targetType(PromotionTargetType v) { this.targetType = v; return this; }
    public Builder targetId(String v) { this.targetId = v; return this; }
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

    public PromotionDdbEntity build() {
      return new PromotionDdbEntity(
          id,
          productId,
          targetType,
          targetId,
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