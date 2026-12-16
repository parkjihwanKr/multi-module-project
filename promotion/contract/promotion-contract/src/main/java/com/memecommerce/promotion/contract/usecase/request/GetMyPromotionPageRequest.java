package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyPromotionPageRequest {
  public static final int DEFAULT_SIZE = 20;
  public static final int MAX_SIZE = 20;

  private final String sub;
  private final PageRequest pageRequest;
  private final String status;

  @Builder
  private GetMyPromotionPageRequest(String sub, PageRequest pageRequest, String status) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sub = sub;
    this.pageRequest = pageRequest;
    this.status = status == null || status.isBlank() ? null : status.trim();
  }

  public static GetMyPromotionPageRequest of(String sub, PageRequest pageRequest, String status) {
    return GetMyPromotionPageRequest.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .status(status)
        .build();
  }

  public static GetMyPromotionPageRequest of(String sub, PageRequest pageRequest) {
    return of(sub, pageRequest, null);
  }
}
