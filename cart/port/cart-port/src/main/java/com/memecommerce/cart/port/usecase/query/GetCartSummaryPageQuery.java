package com.memecommerce.cart.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import lombok.Getter;

@Getter
public final class GetCartSummaryPageQuery {
  private final String sub;
  private final PageRequest<G> pageRequest;

  private GetCartSummaryPageQuery(String sub, PageRequest<G> pageRequest) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pageRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
  }

  public static GetCartSummaryPageQuery of(String sub, PageRequest<G> pageRequest) {
    return new GetCartSummaryPageQuery(sub, pageRequest);
  }
}
