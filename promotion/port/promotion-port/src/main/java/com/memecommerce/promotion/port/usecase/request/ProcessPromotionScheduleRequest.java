package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProcessPromotionScheduleRequest {
  private static final String START = "PROMOTION_START";
  private static final String END = "PROMOTION_END";

  private final String process;
  private final String promotionId;
  private final PromotionTargetType targetType;
  private final String targetId;

  @Builder
  private ProcessPromotionScheduleRequest(
      String process, String promotionId, String targetType, String targetId) {
    this.process = ValidationAssert.requireNonBlank("process", process);
    this.promotionId = ValidationAssert.requireNonBlank("promotionId", promotionId);
    this.targetType = PromotionTargetType.from(targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    ValidationAssert.requireTrue(
        START.equals(process) || END.equals(process),
        "지원하지 않는 프로모션 스케줄 process입니다.");
  }

  public static ProcessPromotionScheduleRequest of(
      String process, String promotionId, String targetType, String targetId) {
    return ProcessPromotionScheduleRequest.builder()
        .process(process)
        .promotionId(promotionId)
        .targetId(targetId)
        .targetType(targetType)
        .build();
  }

  public boolean isStart() {
    return START.equals(process);
  }
}
