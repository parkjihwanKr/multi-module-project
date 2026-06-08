package com.memecommerce.promotion.infra.service;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceQueryRepositoryV1;
import com.memecommerce.promotion.port.service.DailyPromotionPerformanceQueryServiceV1;
import java.util.Optional;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DailyPromotionPerformanceQueryServiceImplV1
    implements DailyPromotionPerformanceQueryServiceV1 {
  private final DailyPromotionPerformanceQueryRepositoryV1 queryRepository;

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
