package com.memecommerce.promotion.infra.performance.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.domain.factory.DailyPromotionPerformanceFactory;
import com.memecommerce.promotion.infra.performance.repository.DailyPromotionPerformanceCommandRepositoryImplV1;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceCommandServiceV1;
import com.memecommerce.promotion.port.performance.usecase.command.DailyPromotionPerformanceCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DailyPromotionPerformanceCommandServiceImplV1
    implements DailyPromotionPerformanceCommandServiceV1 {
  private final DailyPromotionPerformanceFactory factory;
  private final DailyPromotionPerformanceCommandRepositoryImplV1 repository;

  @Override
  public boolean createIfAbsent(DailyPromotionPerformanceCommand command) {
    DailyPromotionPerformance performance =
        factory.of(
            command.getPromotionId(),
            command.getAggregationDate(),
            command.getCumulativeViewCount(),
            command.getCumulativeOrderCount(),
            command.getDailyViewCount(),
            command.getDailyOrderCount(),
            command.getAggregatedAt());
    return repository.createIfAbsent(performance);
  }
}
