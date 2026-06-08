package com.memecommerce.promotion.app.policy;

import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ProcessPromotionScheduleRequest;
import java.time.Instant;
import java.util.List;

public interface PromotionPolicies {
  void validateRegister(
      String requesterSub,
      String promotionProductId,
      String productSnapshotId,
      String productOwnerSub,
      Instant productOnSalesStartAt,
      Instant productOnSalesEndAt,
      Instant startAt,
      Instant endAt);
  void validateConfirmPayment(
      Promotion before, ConfirmPromotionPaymentRequest request);
  void validatePatch(
      Promotion before,
      PatchPromotionRequest request,
      PromotionTargetSnapshot targetSnapshot);
  void validateReject(
      PromotionStatus status, PromotionCancelReason reason);
  void validateApply(
      PromotionStatus status, PromotionCancelReason reason);
  void validateSoftDeleteOrRestore(Promotion before, boolean isFlags);
  List<Promotion> filterSoftDeleteTargets(List<Promotion> promotions, Instant now);
  List<Promotion> filterHardDeleteTargets(List<Promotion> promotions, Instant now);
  void validateGet(Promotion promotion);
  void validateRegistrationPeriod(
      PromotionType type, Instant startAt, Instant endAt, int registeredCount);
  void validateRegistrationPeriodCapacity(PromotionType type, int registeredCount);
  int registrationPeriodLimit(PromotionType type);
  void validateProcessScheduler(ProcessPromotionScheduleRequest request, Promotion promotion);
}
