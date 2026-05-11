package com.memecommerce.promotion.app.policy;

import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.apply.PromotionApplyPolicy;
import com.memecommerce.promotion.app.policy.confirm.PromotionConfirmPaymentPolicy;
import com.memecommerce.promotion.app.policy.patch.PromotionPatchPolicy;
import com.memecommerce.promotion.app.policy.register.PromotionRegistrationPolicy;
import com.memecommerce.promotion.app.policy.reject.PromotionRejectPolicy;
import com.memecommerce.promotion.app.policy.softdelete.PromotionSoftDeleteOrRestorePolicy;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionPoliciesImplV1 implements PromotionPolicies {
  private final PromotionRegistrationPolicy registration;
  private final PromotionPatchPolicy patch;
  private final PromotionRejectPolicy reject;
  private final PromotionApplyPolicy apply;
  private final PromotionConfirmPaymentPolicy confirmPayment;
  private final PromotionSoftDeleteOrRestorePolicy softDeleteOrRestore;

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
      ProductSalesSnapshot productSalesSnapshot) {
    patch.validate(before, request, productSalesSnapshot);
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
  public void validateSoftDeleteOrRestore(Instant deletedAt, boolean isFlags) {
    softDeleteOrRestore.validate(deletedAt, isFlags);
  }
}
