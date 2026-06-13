package com.memecommerce.order.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.OrderType;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyProductOrderPageQuery {
  private final String productOwnerSub;
  private final String status;
  private final List<OrderType> orderTypes;
  private final PageRequest pageRequest;

  @Builder
  private GetMyProductOrderPageQuery(
      String productOwnerSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {
    this.productOwnerSub =
        ValidationAssert.requireNonBlank("productOwnerSub", productOwnerSub).trim();
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.orderTypes = orderTypes == null ? null : List.copyOf(orderTypes);
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }

  public static GetMyProductOrderPageQuery of(
      String productOwnerSub, String status, PageRequest pageRequest) {
    return of(productOwnerSub, status, null, pageRequest);
  }

  public static GetMyProductOrderPageQuery of(
      String productOwnerSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {
    return GetMyProductOrderPageQuery.builder()
        .productOwnerSub(productOwnerSub)
        .status(status)
        .orderTypes(orderTypes)
        .pageRequest(pageRequest)
        .build();
  }
}
