package com.memecommerce.promotion.app.schedule.policy;

import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ProcessPromotionSchedulePolicyImplV1 {
  private static final long DELETED_AT_RETENTION_DAYS = 180L;
  public void validateProcessScheduler(
      ProcessPromotionScheduleRequest request, Promotion promotion) {
    if (!promotion.getTargetType().getCode().equals(request.getTargetType())
        || !promotion.getTargetId().equals(request.getTargetId()))
      throw new PromotionCustomException(PromotionExceptionCode.NOT_MATCH_PROMOTION);
  }

  public List<Promotion> filterSoftDeleteTargets(List<Promotion> promotions, Instant now) {
    return promotions.stream()
        .filter(promotion -> promotion.getDeletedAt() == null)
        .toList();
  }

  public List<Promotion> filterHardDeleteTargets(List<Promotion> promotions, Instant now) {
    Instant deletedAtThreshold = now.minus(DELETED_AT_RETENTION_DAYS, ChronoUnit.DAYS);

    return promotions.stream()
        .filter(promotion -> isExpired(promotion.getDeletedAt(), deletedAtThreshold))
        .toList();
  }

  private boolean isExpired(Instant value, Instant threshold) {
    return value != null && !value.isAfter(threshold);
  }
}
