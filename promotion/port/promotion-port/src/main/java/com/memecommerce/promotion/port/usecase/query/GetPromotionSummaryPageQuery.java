package com.memecommerce.promotion.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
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

  public static GetPromotionSummaryPageQuery from(GetPromotionSummaryPageRequest request) {
    return GetPromotionSummaryPageQuery.builder()
        .pageRequest(request.getPageRequest())
        .status(PromotionStatus.IN_PROGRESS)
        .displayAt(request.getDisplayAt())
        .build();
  }
}
