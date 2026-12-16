package com.memecommerce.promotion.port.schedule.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class RecordPromotionPerformanceCommand {
  private final String promotionId;
  private final long viewCount;
  private final long orderCount;

  @Builder
  private RecordPromotionPerformanceCommand(String promotionId, long viewCount, long orderCount) {
    ValidationAssert.requireNonBlank("promotionId", promotionId);
    ValidationAssert.requireNonNegative("viewCount", viewCount);
    ValidationAssert.requireNonNegative("orderCount", orderCount);
    this.promotionId = promotionId;
    this.viewCount = viewCount;
    this.orderCount = orderCount;
  }

  public static RecordPromotionPerformanceCommand of(
      String promotionId, long viewCount, long orderCount) {
    return RecordPromotionPerformanceCommand.builder()
        .promotionId(promotionId)
        .viewCount(viewCount)
        .orderCount(orderCount)
        .build();
  }
}
