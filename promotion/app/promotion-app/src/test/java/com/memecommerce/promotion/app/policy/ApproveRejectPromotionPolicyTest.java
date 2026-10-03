package com.memecommerce.promotion.app.policy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.promotion.app.policy.apply.ApprovePromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.reject.RejectPromotionPolicyImplV1;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import org.junit.jupiter.api.Test;

class ApproveRejectPromotionPolicyTest {

  private final ApprovePromotionPolicyImplV1 approvePolicy = new ApprovePromotionPolicyImplV1();
  private final RejectPromotionPolicyImplV1 rejectPolicy = new RejectPromotionPolicyImplV1();

  @Test
  void approveAllowsOnlyDraftSubmitted() {
    assertDoesNotThrow(() -> approvePolicy.validate(PromotionStatus.DRAFT_SUBMITTED, null));
    assertThrows(PromotionCustomException.class,
        () -> approvePolicy.validate(PromotionStatus.PAYMENT_PENDING, null));
  }

  @Test
  void rejectAllowsOnlyDraftSubmittedWithReason() {
    assertDoesNotThrow(() -> rejectPolicy.validate(
        PromotionStatus.DRAFT_SUBMITTED, PromotionCancelReason.ADMIN_REJECTED));
    assertThrows(PromotionCustomException.class,
        () -> rejectPolicy.validate(PromotionStatus.PAYMENT_PENDING, PromotionCancelReason.ADMIN_REJECTED));
  }
}
