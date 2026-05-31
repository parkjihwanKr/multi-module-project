package com.memecommerce.order.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageQuery {
  private final String orderedSub;
  private final String status;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMyOrderPageQuery(
      String orderedSub, String status, PageRequest<G> pageRequest) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub).trim();
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }

  public static GetMyOrderPageQuery of(
      String orderedSub, String status, PageRequest<G> pageRequest) {
    return GetMyOrderPageQuery.builder()
        .orderedSub(orderedSub)
        .status(status)
        .pageRequest(pageRequest)
        .build();
  }
}
