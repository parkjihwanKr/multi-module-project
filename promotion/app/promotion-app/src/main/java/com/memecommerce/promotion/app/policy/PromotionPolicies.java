package com.memecommerce.promotion.app.policy;

import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import java.time.Instant;
import java.util.List;

public interface PromotionPolicies {
  void validateReject(
      PromotionStatus status, PromotionCancelReason reason);
  void validateApply(
      PromotionStatus status, PromotionCancelReason reason);
  void validateSoftDeleteOrRestore(Promotion before, boolean isFlags);
  void validateApproveFinal(String sub, String role, PromotionStatus status);
  List<Promotion> filterSoftDeleteTargets(List<Promotion> promotions, Instant now);
  List<Promotion> filterHardDeleteTargets(List<Promotion> promotions, Instant now);
  void validateGet(Promotion promotion);
  void validateRegistrationPeriod(
      PromotionType type, Instant startAt, Instant endAt, int registeredCount);
  void validateRegistrationPeriodCapacity(PromotionType type, int registeredCount);
  int registrationPeriodLimit(PromotionType type);
  void validateProcessScheduler(ProcessPromotionScheduleRequest request, Promotion promotion);
}
