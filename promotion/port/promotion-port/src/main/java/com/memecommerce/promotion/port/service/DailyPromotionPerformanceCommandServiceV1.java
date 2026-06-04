package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;

public interface DailyPromotionPerformanceCommandServiceV1 {
  boolean createIfAbsent(DailyPromotionPerformance performance);
}
