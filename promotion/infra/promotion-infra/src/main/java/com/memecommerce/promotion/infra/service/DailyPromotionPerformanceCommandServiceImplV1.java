package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceAtomicRepositoryV1;
import com.memecommerce.promotion.port.service.DailyPromotionPerformanceCommandServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DailyPromotionPerformanceCommandServiceImplV1
    implements DailyPromotionPerformanceCommandServiceV1 {
  private final DailyPromotionPerformanceAtomicRepositoryV1 atomicRepository;

  @Override
  public boolean createIfAbsent(DailyPromotionPerformance performance) {
    return atomicRepository.createIfAbsent(performance);
  }
}
