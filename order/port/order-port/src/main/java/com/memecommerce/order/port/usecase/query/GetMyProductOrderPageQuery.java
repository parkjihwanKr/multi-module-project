package com.memecommerce.order.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyProductOrderPageQuery {
  private final String productOwnerSub;
  private final String status;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMyProductOrderPageQuery(
      String productOwnerSub, String status, PageRequest<G> pageRequest) {
    this.productOwnerSub =
        ValidationAssert.requireNonBlank("productOwnerSub", productOwnerSub).trim();
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }

  public static GetMyProductOrderPageQuery of(
      String productOwnerSub, String status, PageRequest<G> pageRequest) {
    return GetMyProductOrderPageQuery.builder()
        .productOwnerSub(productOwnerSub)
        .status(status)
        .pageRequest(pageRequest)
        .build();
  }
}
