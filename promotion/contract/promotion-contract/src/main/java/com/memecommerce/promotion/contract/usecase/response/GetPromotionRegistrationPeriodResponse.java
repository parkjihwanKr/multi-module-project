package com.memecommerce.promotion.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionRegistrationPeriodResponse {
  private final boolean isAvailable;
  private final String type;
  private final int limit;
  private final int registeredCount;
  private final int remainingCount;
  private final String message;

  @Builder
  private GetPromotionRegistrationPeriodResponse(
      boolean isAvailable,
      String type,
      int limit,
      int registeredCount,
      int remainingCount,
      String message) {
    this.isAvailable = isAvailable;
    this.type = type;
    this.limit = limit;
    this.registeredCount = registeredCount;
    this.remainingCount = remainingCount;
    this.message = message;
  }

  public static GetPromotionRegistrationPeriodResponse of(
      String type, int limit, int registeredCount) {
    int remainingCount = Math.max(0, limit - registeredCount);
    boolean isAvailable = remainingCount > 0;
    return GetPromotionRegistrationPeriodResponse.builder()
        .isAvailable(isAvailable)
        .type(type)
        .limit(limit)
        .registeredCount(registeredCount)
        .remainingCount(remainingCount)
        .message(isAvailable
            ? "등록 가능한 프로모션 기간입니다."
            : "같은 기간 내 등록 가능한 프로모션 수량을 초과했습니다.")
        .build();
  }
}
