package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.port.usecase.command.DailyPromotionPerformanceCommand;

public interface DailyPromotionPerformanceCommandServiceV1 {
  boolean createIfAbsent(DailyPromotionPerformanceCommand command);
}
