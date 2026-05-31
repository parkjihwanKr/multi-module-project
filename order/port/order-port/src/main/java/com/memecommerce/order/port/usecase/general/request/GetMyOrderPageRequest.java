package com.memecommerce.order.port.usecase.general.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageRequest {
  private final String sub;
  private final String status;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMyOrderPageRequest(String sub, String status, PageRequest<G> pageRequest) {
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.pageRequest = pageRequest;
  }

  public static GetMyOrderPageRequest of(String sub, String status, PageRequest<G> pageRequest) {
    return new GetMyOrderPageRequest(sub, status, pageRequest);
  }
}
