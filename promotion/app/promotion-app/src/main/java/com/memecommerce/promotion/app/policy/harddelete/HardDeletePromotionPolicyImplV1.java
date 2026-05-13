package com.memecommerce.promotion.app.policy.harddelete;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class HardDeletePromotionPolicyImplV1 implements HardDeletePromotionPolicy {
  private static final long DELETED_AT_RETENTION_DAYS = 180L;

  @Override
  public List<Promotion> filterTargets(List<Promotion> promotions, Instant now) {
    Instant deletedAtThreshold = now.minus(DELETED_AT_RETENTION_DAYS, ChronoUnit.DAYS);

    return promotions.stream()
        .filter(promotion -> isExpired(promotion.getDeletedAt(), deletedAtThreshold))
        .toList();
  }

  private boolean isExpired(Instant value, Instant threshold) {
    return value != null && !value.isAfter(threshold);
  }
}
