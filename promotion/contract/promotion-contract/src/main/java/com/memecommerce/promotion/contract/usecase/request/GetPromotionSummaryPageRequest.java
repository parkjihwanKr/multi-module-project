package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionSummaryPageRequest {
  public static final int DEFAULT_SIZE = 5;
  public static final int MAX_SIZE = 5;

  private final PageRequest pageRequest;
  private final Instant displayAt;

  @Builder
  private GetPromotionSummaryPageRequest(PageRequest pageRequest) {
    ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.pageRequest = pageRequest;
    this.displayAt = Instant.now();
  }
  
  public static GetPromotionSummaryPageRequest of(PageRequest pageRequest) {
    return GetPromotionSummaryPageRequest.builder()
        .pageRequest(pageRequest)
        .build();
  }
}
