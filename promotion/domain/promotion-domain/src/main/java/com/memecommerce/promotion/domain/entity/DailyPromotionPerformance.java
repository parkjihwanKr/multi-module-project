package com.memecommerce.promotion.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

/**
 * 프로모션 기간 동안 날짜별 누적값과 일별 증가량을 저장한다.
 *
 * <p>PK: promotionId, SK: aggregationDate (yyyy-MM-dd)
 */
@DynamoDbImmutable(builder = DailyPromotionPerformance.Builder.class)
public final class DailyPromotionPerformance {

  private final String promotionId;
  private final String aggregationDate;
  private final Long cumulativeViewCount;
  private final Long cumulativeOrderCount;
  private final Long dailyViewCount;
  private final Long dailyOrderCount;
  private final Instant aggregatedAt;
  private final Long ver;

  private DailyPromotionPerformance(
      String promotionId,
      String aggregationDate,
      Long cumulativeViewCount,
      Long cumulativeOrderCount,
      Long dailyViewCount,
      Long dailyOrderCount,
      Instant aggregatedAt,
      Long ver) {
    this.promotionId = promotionId;
    this.aggregationDate = aggregationDate;
    this.cumulativeViewCount = cumulativeViewCount;
    this.cumulativeOrderCount = cumulativeOrderCount;
    this.dailyViewCount = dailyViewCount;
    this.dailyOrderCount = dailyOrderCount;
    this.aggregatedAt = aggregatedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("promotionId")
  public String getPromotionId() {
    return promotionId;
  }

  @DynamoDbSortKey
  @DynamoDbAttribute("aggregationDate")
  public String getAggregationDate() {
    return aggregationDate;
  }

  @DynamoDbAttribute("cumulativeViewCount")
  public Long getCumulativeViewCount() {
    return cumulativeViewCount;
  }

  @DynamoDbAttribute("cumulativeOrderCount")
  public Long getCumulativeOrderCount() {
    return cumulativeOrderCount;
  }

  @DynamoDbAttribute("dailyViewCount")
  public Long getDailyViewCount() {
    return dailyViewCount;
  }

  @DynamoDbAttribute("dailyOrderCount")
  public Long getDailyOrderCount() {
    return dailyOrderCount;
  }

  @DynamoDbAttribute("aggregatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getAggregatedAt() {
    return aggregatedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private String promotionId;
    private String aggregationDate;
    private Long cumulativeViewCount;
    private Long cumulativeOrderCount;
    private Long dailyViewCount;
    private Long dailyOrderCount;
    private Instant aggregatedAt;
    private Long ver;

    public Builder() {}

    public Builder promotionId(String value) {
      this.promotionId = value;
      return this;
    }

    public Builder aggregationDate(String value) {
      this.aggregationDate = value;
      return this;
    }

    public Builder cumulativeViewCount(Long value) {
      this.cumulativeViewCount = value;
      return this;
    }

    public Builder cumulativeOrderCount(Long value) {
      this.cumulativeOrderCount = value;
      return this;
    }

    public Builder dailyViewCount(Long value) {
      this.dailyViewCount = value;
      return this;
    }

    public Builder dailyOrderCount(Long value) {
      this.dailyOrderCount = value;
      return this;
    }

    public Builder aggregatedAt(Instant value) {
      this.aggregatedAt = value;
      return this;
    }

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public DailyPromotionPerformance build() {
      return new DailyPromotionPerformance(
          promotionId,
          aggregationDate,
          cumulativeViewCount,
          cumulativeOrderCount,
          dailyViewCount,
          dailyOrderCount,
          aggregatedAt,
          ver);
    }
  }
}
