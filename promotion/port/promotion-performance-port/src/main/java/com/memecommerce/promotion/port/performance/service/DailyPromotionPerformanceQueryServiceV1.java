package com.memecommerce.promotion.port.performance.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import java.util.Optional;
import java.util.List;

public interface DailyPromotionPerformanceQueryServiceV1 {
  Optional<DailyPromotionPerformance> get(String promotionId, String aggregationDate);
  Optional<DailyPromotionPerformance> getLatestBefore(String promotionId, String aggregationDate);
  List<DailyPromotionPerformance> getList(String promotionId);
}
