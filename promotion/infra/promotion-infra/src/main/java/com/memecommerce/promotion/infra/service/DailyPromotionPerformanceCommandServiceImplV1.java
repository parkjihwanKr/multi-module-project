package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.domain.factory.DailyPromotionPerformanceFactory;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceAtomicRepositoryV1;
import com.memecommerce.promotion.port.service.DailyPromotionPerformanceCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.DailyPromotionPerformanceCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DailyPromotionPerformanceCommandServiceImplV1
    implements DailyPromotionPerformanceCommandServiceV1 {
  private final DailyPromotionPerformanceFactory factory;
  private final DailyPromotionPerformanceAtomicRepositoryV1 atomicRepository;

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
    return atomicRepository.createIfAbsent(performance);
  }
}
