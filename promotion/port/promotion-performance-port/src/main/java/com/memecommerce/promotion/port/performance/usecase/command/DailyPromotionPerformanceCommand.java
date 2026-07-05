package com.memecommerce.promotion.port.performance.usecase.command;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DailyPromotionPerformanceCommand {

  private final String promotionId;
  private final String aggregationDate;
  private final long cumulativeViewCount;
  private final long cumulativeOrderCount;
  private final long dailyViewCount;
  private final long dailyOrderCount;
  private final Instant aggregatedAt;

  @Builder
  public DailyPromotionPerformanceCommand
      (String promotionId, String aggregationDate,
      long cumulativeViewCount, long cumulativeOrderCount, long previousViewCount,
      long previousOrderCount, Instant aggregatedAt) {
    this.promotionId = promotionId;
    this.aggregationDate = aggregationDate;
    this.cumulativeViewCount = cumulativeViewCount;
    this.cumulativeOrderCount = cumulativeOrderCount;
    this.dailyViewCount = Math.max(0L, cumulativeViewCount - previousViewCount);
    this.dailyOrderCount = Math.max(0L, cumulativeOrderCount - previousOrderCount);
    this.aggregatedAt = aggregatedAt;
  }

  public static DailyPromotionPerformanceCommand of(
      String promotionId, String aggregationDate,
      long cumulativeViewCount, long cumulativeOrderCount, long previousViewCount,
      long previousOrderCount, Instant aggregatedAt) {
    return DailyPromotionPerformanceCommand.builder()
        .promotionId(promotionId)
        .aggregationDate(aggregationDate)
        .cumulativeViewCount(cumulativeViewCount)
        .cumulativeOrderCount(cumulativeOrderCount)
        .previousViewCount(previousViewCount)
        .previousOrderCount(previousOrderCount)
        .aggregatedAt(aggregatedAt)
        .build();
  }
}
