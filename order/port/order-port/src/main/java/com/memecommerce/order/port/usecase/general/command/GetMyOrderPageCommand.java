package com.memecommerce.order.port.usecase.general.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageCommand {
  private final String sub;
  private final String status;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMyOrderPageCommand(String sub, String status, PageRequest<G> pageRequest) {
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.pageRequest = pageRequest;
  }
}
