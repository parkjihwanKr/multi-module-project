package com.memecommerce.promotion.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CleanupPromotionResponse {
  private final int softDeletedCount;
  private final int hardDeletedCount;

  @Builder
  private CleanupPromotionResponse(
      int softDeletedCount, int hardDeletedCount) {
    this.softDeletedCount = softDeletedCount;
    this.hardDeletedCount = hardDeletedCount;
  }

  public int totalDeletedCount() {
    return softDeletedCount + hardDeletedCount;
  }

  public static CleanupPromotionResponse of(
      int softDeletedCount, int hardDeletedCount) {
    return CleanupPromotionResponse.builder()
        .softDeletedCount(softDeletedCount)
        .hardDeletedCount(hardDeletedCount)
        .build();
  }
}
