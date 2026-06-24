package com.memecommerce.order.port.usecase.general.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageCommand {
  private final String sub;
  private final String status;
  private final PageRequest pageRequest;

  @Builder
  private GetMyOrderPageCommand(String sub, String status, PageRequest pageRequest) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.pageRequest = pageRequest;
  }
}
