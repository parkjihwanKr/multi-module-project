package com.memecommerce.cart.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCartSummaryPageRequest {
  private final String sub;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetCartSummaryPageRequest(String sub, PageRequest<G> pageRequest) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pageRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
  }

  public static GetCartSummaryPageRequest of(String sub, PageRequest<G> pageRequest){
    return GetCartSummaryPageRequest.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .build();
  }
}
