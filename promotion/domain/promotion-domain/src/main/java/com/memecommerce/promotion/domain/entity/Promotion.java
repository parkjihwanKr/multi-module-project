package com.memecommerce.promotion.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

/**
 * Promotion 엔티티.
 *
 * - 상품 자체의 속성이 아니라, 상품을 어떤 기간 동안 어떤 형태로 노출할지 관리한다.
 * - 핫딜, 상단 프로모션, 유료 광고성 노출은 Product가 아니라 Promotion 원장에 기록한다.
 *
 * 기본 테이블:
 * - PK: id
 *
 * GSI 매핑:
 * 1) ProductIdIndex
 *    - PK: productId
 * 2) UserSubCreatedAtIndex
 *    - PK: userSub
 *    - SK: createdAt
 * 3) StatusStartAtIndex
 *    - PK: status
 *    - SK: startAt
 */
@DynamoDbImmutable(builder = Promotion.Builder.class)
public final class Promotion {

  private final String id;
  private final String productId;
  private final String userSub;
  private final String type;
  private final String status;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  public Promotion(
      String id,
      String productId,
      String userSub,
      String type,
      String status,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      Instant createdAt,
      Instant updatedAt,
      Long ver
  ) {
    this.id = id;
    this.productId = productId;
    this.userSub = userSub;
    this.type = type;
    this.status = status;
    this.title = title;
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("productId")
  @DynamoDbSecondaryPartitionKey(indexNames = { "ProductIdIndex" })
  public String getProductId() { return productId; }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { "UserSubCreatedAtIndex" })
  public String getUserSub() { return userSub; }

  @DynamoDbAttribute("type")
  public String getType() { return type; }

  @DynamoDbAttribute("status")
  @DynamoDbSecondaryPartitionKey(indexNames = { "StatusStartAtIndex" })
  public String getStatus() { return status; }

  @DynamoDbAttribute("title")
  public String getTitle() { return title; }

  @DynamoDbAttribute("description")
  public String getDescription() { return description; }

  @DynamoDbAttribute("promotionFee")
  public BigDecimal getPromotionFee() { return promotionFee; }

  @DynamoDbAttribute("startAt")
  @DynamoDbSecondarySortKey(indexNames = { "StatusStartAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getStartAt() { return startAt; }

  @DynamoDbAttribute("endAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getEndAt() { return endAt; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbSecondarySortKey(indexNames = { "UserSubCreatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  public static Builder builder() { return new Builder(); }

  public static final class Builder {
    private String id;
    private String productId;
    private String userSub;
    private String type;
    private String status;
    private String title;
    private String description;
    private BigDecimal promotionFee;
    private Instant startAt;
    private Instant endAt;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder type(String v) { this.type = v; return this; }
    public Builder status(String v) { this.status = v; return this; }
    public Builder title(String v) { this.title = v; return this; }
    public Builder description(String v) { this.description = v; return this; }
    public Builder promotionFee(BigDecimal v) { this.promotionFee = v; return this; }
    public Builder startAt(Instant v) { this.startAt = v; return this; }
    public Builder endAt(Instant v) { this.endAt = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Promotion build() {
      return new Promotion(
          id,
          productId,
          userSub,
          type,
          status,
          title,
          description,
          promotionFee,
          startAt,
          endAt,
          createdAt,
          updatedAt,
          ver
      );
    }
  }
}
