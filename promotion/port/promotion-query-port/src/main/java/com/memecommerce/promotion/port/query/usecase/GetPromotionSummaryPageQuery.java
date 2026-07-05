package com.memecommerce.promotion.port.query.usecase;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionSummaryPageQuery {
  private final PageRequest pageRequest;
  private final PromotionStatus status;
  private final Instant displayAt;

  @Builder
  private GetPromotionSummaryPageQuery(
      PageRequest pageRequest,
      PromotionStatus status,
      Instant displayAt) {
    this.pageRequest = pageRequest;
    this.status = status;
    this.displayAt = displayAt;
  }

  public static GetPromotionSummaryPageQuery of(
      PageRequest pageRequest,
      PromotionStatus status,
      Instant displayAt) {
    return GetPromotionSummaryPageQuery.builder()
        .pageRequest(pageRequest)
        .status(status)
        .displayAt(displayAt)
        .build();
  }
}