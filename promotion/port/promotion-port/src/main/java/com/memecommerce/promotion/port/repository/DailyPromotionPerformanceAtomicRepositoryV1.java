package com.memecommerce.promotion.port.repository;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;

public interface DailyPromotionPerformanceAtomicRepositoryV1 {
  boolean createIfAbsent(DailyPromotionPerformance performance);
}
