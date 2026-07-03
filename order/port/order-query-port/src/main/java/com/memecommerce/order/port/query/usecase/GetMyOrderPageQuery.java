package com.memecommerce.order.port.query.usecase;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.entity.OrderType;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageQuery {
  private final String orderedSub;
  private final String status;
  private final List<OrderType> orderTypes;
  private final PageRequest pageRequest;

  @Builder
  public GetMyOrderPageQuery(
      String orderedSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {
    this.orderedSub = orderedSub;
    this.status = status;
    this.orderTypes = orderTypes;
    this.pageRequest = pageRequest;
  }

  public static GetMyOrderPageQuery of(
      String orderedSub, String status, PageRequest pageRequest) {
    return of(orderedSub, status, null, pageRequest);
  }

  public static GetMyOrderPageQuery of(
      String orderedSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {
    return GetMyOrderPageQuery.builder()
        .orderedSub(orderedSub)
        .status(status)
        .orderTypes(orderTypes)
        .pageRequest(pageRequest)
        .build();
  }
}
