package com.memecommerce.cart.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCartSummaryPageRequest {
  private final String sub;
  private final PageRequest pageRequest;
  private final String status;

  @Builder
  private GetCartSummaryPageRequest(String sub, PageRequest pageRequest, String status) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pageRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
    this.status = status == null || status.isBlank() ? null : status.trim();
  }

  public static GetCartSummaryPageRequest of(String sub, PageRequest pageRequest, String status){
    return GetCartSummaryPageRequest.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .status(status)
        .build();
  }

  public static GetCartSummaryPageRequest of(String sub, PageRequest pageRequest) {
    return of(sub, pageRequest, null);
  }
}
