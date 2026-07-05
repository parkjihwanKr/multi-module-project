package com.memecommerce.promotion.port.performance.service;

import com.memecommerce.promotion.port.performance.usecase.command.DailyPromotionPerformanceCommand;

public interface DailyPromotionPerformanceCommandServiceV1 {
  boolean createIfAbsent(DailyPromotionPerformanceCommand command);
}
