package com.memecommerce.promotion.app.schedule;

import com.memecommerce.promotion.app.schedule.policy.ProcessPromotionSchedulePolicyImplV1;
import com.memecommerce.promotion.contract.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.CleanupPromotionResponse;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.schedule.service.PromotionScheduleServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionRetentionApplicationServiceImplV1
    implements PromotionRetentionApplicationServiceV1 {

  private final Clock clock;
  private final PromotionQueryServiceV1 queryService;
  private final PromotionScheduleServiceV1 scheduleService;
  private final ProcessPromotionSchedulePolicyImplV1 policy;

  @Override
  public CleanupPromotionResponse cleanupExpired() {
    Instant now = Instant.now(clock);

    int softDeletedCount = softDeleteExpiredPromotions(now);
    // 원본의 물리 삭제는 S3 아카이브를 검증하는 워커가 수행한다.
    return CleanupPromotionResponse.of(softDeletedCount, 0);
  }

  private int softDeleteExpiredPromotions(Instant now) {
    List<Promotion> promotions = queryService.getSoftDeleteTargets(now);
    List<Promotion> softDeleteTargets = policy.filterSoftDeleteTargets(promotions, now);

    if (softDeleteTargets.isEmpty()) return 0;

    return scheduleService.softDelete(softDeleteTargets);
  }
}
