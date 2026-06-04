package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class RecordPromotionPerformanceCommand {
  private final String promotionId;
  private final long viewCount;
  private final long orderCount;

  private RecordPromotionPerformanceCommand(
      String promotionId,
      long viewCount,
      long orderCount) {
    this.promotionId = ValidationAssert.requireNonBlank("promotionId", promotionId);
    ValidationAssert.requireTrue(viewCount >= 0, "viewCount는 0 이상이어야 합니다.");
    ValidationAssert.requireTrue(orderCount >= 0, "orderCount는 0 이상이어야 합니다.");
    this.viewCount = viewCount;
    this.orderCount = orderCount;
  }

  public static RecordPromotionPerformanceCommand of(
      String promotionId,
      long viewCount,
      long orderCount) {
    return new RecordPromotionPerformanceCommand(promotionId, viewCount, orderCount);
  }
}
