package com.memecommerce.promotion.app;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.response.CleanupPromotionResponse;
import com.memecommerce.promotion.port.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionRetentionApplicationServiceImplV1
    implements PromotionRetentionApplicationServiceV1 {

  private final Clock clock;
  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  @Override
  public CleanupPromotionResponse cleanupExpired() {
    Instant now = Instant.now(clock);

    int softDeletedCount = softDeleteExpiredPromotions(now);
    int hardDeletedCount = hardDeleteExpiredPromotions(now);

    return CleanupPromotionResponse.of(softDeletedCount, hardDeletedCount);
  }

  private int softDeleteExpiredPromotions(Instant now) {
    List<Promotion> promotions = queryService.getSoftDeleteTargets(now);
    List<Promotion> softDeleteTargets = policies.filterSoftDeleteTargets(promotions, now);

    if (softDeleteTargets.isEmpty()) return 0;

    return commandService.softDelete(softDeleteTargets);
  }

  private int hardDeleteExpiredPromotions(Instant now) {
    List<Promotion> promotions = queryService.getHardDeleteTargets(now);
    List<Promotion> hardDeleteTargets = policies.filterHardDeleteTargets(promotions, now);

    if (hardDeleteTargets.isEmpty()) return 0;

    return commandService.hardDelete(hardDeleteTargets);
  }
}
