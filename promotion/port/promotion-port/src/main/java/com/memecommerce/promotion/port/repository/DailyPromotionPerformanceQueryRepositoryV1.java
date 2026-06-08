package com.memecommerce.promotion.port.repository;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import java.util.Optional;
import java.util.List;

public interface DailyPromotionPerformanceQueryRepositoryV1 {
  Optional<DailyPromotionPerformance> getLatestBefore(String promotionId, String aggregationDate);
  List<DailyPromotionPerformance> getList(String promotionId);
}
