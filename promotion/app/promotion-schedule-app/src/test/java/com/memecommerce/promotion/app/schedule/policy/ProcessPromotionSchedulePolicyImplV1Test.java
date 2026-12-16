package com.memecommerce.promotion.app.schedule.policy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import org.junit.jupiter.api.Test;

class ProcessPromotionSchedulePolicyImplV1Test {

  private final ProcessPromotionSchedulePolicyImplV1 policy =
      new ProcessPromotionSchedulePolicyImplV1();

  @Test
  void acceptsSchedulerRequestForTheMatchingPromotionTarget() {
    assertDoesNotThrow(
        () -> policy.validateProcessScheduler(request("PRODUCT", "product-1"), promotion()));
  }

  @Test
  void rejectsSchedulerRequestForADifferentPromotionTarget() {
    assertThrows(
        PromotionCustomException.class,
        () -> policy.validateProcessScheduler(request("PRODUCT", "product-2"), promotion()));
  }

  private static ProcessPromotionScheduleRequest request(String targetType, String targetId) {
    return ProcessPromotionScheduleRequest.of(
        "PROMOTION_START", "promotion-1", targetType, targetId);
  }

  private static Promotion promotion() {
    return Promotion.builder()
        .id("promotion-1")
        .targetType(PromotionTargetType.PRODUCT)
        .targetId("product-1")
        .build();
  }
}
