package com.memecommerce.promotion.infra.performance.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.performance.repository.DailyPromotionPerformanceQueryRepositoryImplV1;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceQueryServiceV1;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DailyPromotionPerformanceQueryServiceImplV1
    implements DailyPromotionPerformanceQueryServiceV1 {
  private final DailyPromotionPerformanceQueryRepositoryImplV1 queryRepository;

  @Override
  public Optional<DailyPromotionPerformance> get(String promotionId, String aggregationDate) {
    return queryRepository.get(promotionId, aggregationDate);
  }

  @Override
  public Optional<DailyPromotionPerformance> getLatestBefore(
      String promotionId,
      String aggregationDate) {
    return queryRepository.getLatestBefore(promotionId, aggregationDate);
  }

  @Override
  public List<DailyPromotionPerformance> getList(String promotionId) {
    return queryRepository.getList(promotionId);
  }
}
