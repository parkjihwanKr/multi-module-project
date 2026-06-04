package com.memecommerce.promotion.domain.factory;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import java.time.Instant;

public class DailyPromotionPerformanceFactory {

  public DailyPromotionPerformance of(
      String promotionId,
      String aggregationDate,
      long cumulativeViewCount,
      long cumulativeOrderCount,
      long dailyViewCount,
      long dailyOrderCount,
      Instant aggregatedAt) {
    return DailyPromotionPerformance.builder()
        .promotionId(promotionId)
        .aggregationDate(aggregationDate)
        .cumulativeViewCount(cumulativeViewCount)
        .cumulativeOrderCount(cumulativeOrderCount)
        .dailyViewCount(dailyViewCount)
        .dailyOrderCount(dailyOrderCount)
        .aggregatedAt(aggregatedAt)
        .build();
  }
}
