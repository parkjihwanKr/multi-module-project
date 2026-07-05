package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyPromotionPageRequest {
  public static final int DEFAULT_SIZE = 5;
  public static final int MAX_SIZE = 5;

  private final String sub;
  private final PageRequest pageRequest;

  @Builder
  private GetMyPromotionPageRequest(String sub, PageRequest pageRequest) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sub = sub;
    this.pageRequest = pageRequest;
  }

  public static GetMyPromotionPageRequest of(String sub, PageRequest pageRequest) {
    return GetMyPromotionPageRequest.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .build();
  }
}
