package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionSummaryPageRequest {
  public static final int DEFAULT_SIZE = 20;
  public static final int MAX_SIZE = 20;

  private final PageRequest pageRequest;
  private final String status;
  private final Instant displayAt;

  @Builder
  private GetPromotionSummaryPageRequest(PageRequest pageRequest, String status) {
    ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.pageRequest = pageRequest;
    this.status = normalizeStatus(status);
    this.displayAt = Instant.now();
  }
  
  public static GetPromotionSummaryPageRequest of(PageRequest pageRequest, String status) {
    return GetPromotionSummaryPageRequest.builder()
        .pageRequest(pageRequest)
        .status(status)
        .build();
  }

  public static GetPromotionSummaryPageRequest of(PageRequest pageRequest) {
    return of(pageRequest, null);
  }

  private static String normalizeStatus(String status) {
    if (status == null || status.isBlank()) return null;
    return status.trim();
  }
}
