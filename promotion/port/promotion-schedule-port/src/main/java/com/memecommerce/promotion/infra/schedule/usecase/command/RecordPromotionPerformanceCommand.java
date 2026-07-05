package com.memecommerce.promotion.infra.schedule.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class RecordPromotionPerformanceCommand {
  private final String promotionId;
  private final long viewCount;
  private final long orderCount;

  @Builder
  private RecordPromotionPerformanceCommand(
      String promotionId,
      long viewCount,
      long orderCount) {
    this.promotionId = promotionId;
    this.viewCount = viewCount;
    this.orderCount = orderCount;
  }

  public static RecordPromotionPerformanceCommand of(
      String promotionId,
      long viewCount,
      long orderCount) {
    return RecordPromotionPerformanceCommand.builder()
        .promotionId(promotionId)
        .viewCount(viewCount)
        .orderCount(orderCount)
        .build();
  }
}
