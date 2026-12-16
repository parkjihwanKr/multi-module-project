package com.memecommerce.cart.port.usecase.query;

import com.memecommerce.cart.domain.entity.CartStatus;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import lombok.Getter;

@Getter
public final class GetCartSummaryPageQuery {
  private final String sub;
  private final PageRequest pageRequest;
  private final CartStatus status;

  private GetCartSummaryPageQuery(String sub, PageRequest pageRequest, CartStatus status) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pageRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
    this.status = status;
  }

  public static GetCartSummaryPageQuery of(String sub, PageRequest pageRequest, CartStatus status) {
    return new GetCartSummaryPageQuery(sub, pageRequest, status);
  }

  public static GetCartSummaryPageQuery of(String sub, PageRequest pageRequest) {
    return of(sub, pageRequest, null);
  }
}
