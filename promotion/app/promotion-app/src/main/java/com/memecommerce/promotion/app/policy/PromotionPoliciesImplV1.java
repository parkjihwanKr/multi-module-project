package com.memecommerce.promotion.app.policy;

import com.memecommerce.promotion.app.policy.processschedule.ProcessPromotionSchedulePolicy;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.app.policy.apply.ApplyPromotionPolicy;
import com.memecommerce.promotion.app.policy.confirm.ConfirmPromotionPaymentPolicy;
import com.memecommerce.promotion.app.policy.harddelete.HardDeletePromotionPolicy;
import com.memecommerce.promotion.app.policy.patch.PatchPromotionPolicy;
import com.memecommerce.promotion.app.policy.register.RegisterPromotionPolicy;
import com.memecommerce.promotion.app.policy.reject.RejectPromotionPolicy;
import com.memecommerce.promotion.app.policy.registrationperiod.PromotionRegistrationPeriodPolicy;
import com.memecommerce.promotion.app.policy.softdelete.SoftDeleteOrRestorePromotionPolicy;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ProcessPromotionScheduleRequest;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionPoliciesImplV1 implements PromotionPolicies {
  private final RegisterPromotionPolicy registration;
  private final PatchPromotionPolicy patch;
  private final RejectPromotionPolicy reject;
  private final ApplyPromotionPolicy apply;
  private final ConfirmPromotionPaymentPolicy confirmPayment;
  private final SoftDeleteOrRestorePromotionPolicy softDeleteOrRestore;
  private final HardDeletePromotionPolicy hardDelete;
  private final PromotionRegistrationPeriodPolicy registrationPeriod;
  private final ProcessPromotionSchedulePolicy promotionSchedule;

  @Override
  public void validateRegister(
      String requesterSub,
      String promotionProductId,
      String productSnapshotId,
      String productOwnerSub,
      Instant productOnSalesStartAt,
      Instant productOnSalesEndAt,
      Instant startAt,
      Instant endAt) {
    registration.validate(
        requesterSub,
        promotionProductId,
        productSnapshotId,
        productOwnerSub,
        productOnSalesStartAt,
        productOnSalesEndAt,
        startAt,
        endAt);
  }

  @Override
  public void validateConfirmPayment(
      Promotion before, ConfirmPromotionPaymentRequest request) {
    confirmPayment.validate(before, request);
  }

  @Override
  public void validatePatch(
      Promotion before,
      PatchPromotionRequest request,
      PromotionTargetSnapshot targetSnapshot) {
    patch.validate(before, request, targetSnapshot);
  }

  @Override
  public void validateReject(
      PromotionStatus status, PromotionCancelReason reason) {
    reject.validate(status, reason);
  }

  @Override
  public void validateApply(
      PromotionStatus status, PromotionCancelReason reason) {
    apply.validate(status, reason);
  }

  @Override
  public void validateSoftDeleteOrRestore(Promotion before, boolean isFlags) {
    softDeleteOrRestore.validate(before, isFlags);
  }

  @Override
  public List<Promotion> filterSoftDeleteTargets(List<Promotion> promotions, Instant now) {
    return promotions.stream()
        .filter(promotion -> promotion.getDeletedAt() == null)
        .toList();
  }

  @Override
  public List<Promotion> filterHardDeleteTargets(List<Promotion> promotions, Instant now) {
    return hardDelete.filterTargets(promotions, now);
  }

  @Override
  public void validateGet(Promotion promotion) {
  }

  @Override
  public void validateRegistrationPeriod(
      PromotionType type, Instant startAt, Instant endAt, int registeredCount) {
    registrationPeriod.validate(type, startAt, endAt, registeredCount);
  }

  @Override
  public void validateRegistrationPeriodCapacity(PromotionType type, int registeredCount) {
    registrationPeriod.validateCapacity(type, registeredCount);
  }

  @Override
  public int registrationPeriodLimit(PromotionType type) {
    return registrationPeriod.registrationLimit(type);
  }

  @Override
  public void validateProcessScheduler(
      ProcessPromotionScheduleRequest request, Promotion promotion) {
    promotionSchedule.validate(request, promotion);
  }
}
