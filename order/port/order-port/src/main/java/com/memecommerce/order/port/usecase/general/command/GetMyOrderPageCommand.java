package com.memecommerce.order.port.usecase.general.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageCommand {
  private final String sub;
  private final String status;
  private final PageRequest pageRequest;

  @Builder
  private GetMyOrderPageCommand(String sub, String status, PageRequest pageRequest) {
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = normalizeStatusOrNull(status);
    this.pageRequest = pageRequest;
  }

  private static String normalizeStatusOrNull(String status) {
    if (status == null) return null;
    String s = status.trim();
    return s.isEmpty() ? null : s;
  }
}
