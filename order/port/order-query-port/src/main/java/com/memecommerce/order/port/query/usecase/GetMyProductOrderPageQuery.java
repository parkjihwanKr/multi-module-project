package com.memecommerce.order.port.query.usecase;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.entity.OrderType;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyProductOrderPageQuery {
  private final String itemOwnerSub;
  private final String status;
  private final List<OrderType> orderTypes;
  private final PageRequest pageRequest;

  @Builder
  private GetMyProductOrderPageQuery(
      String itemOwnerSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {
    this.itemOwnerSub = itemOwnerSub;
    this.status = status;
    this.orderTypes = orderTypes;
    this.pageRequest = pageRequest;
  }

  public static GetMyProductOrderPageQuery of(
      String itemOwnerSub, String status, PageRequest pageRequest) {
    return of(itemOwnerSub, status, null, pageRequest);
  }

  public static GetMyProductOrderPageQuery of(
      String itemOwnerSub, String status, List<OrderType> orderTypes, PageRequest pageRequest) {
    return GetMyProductOrderPageQuery.builder()
        .itemOwnerSub(itemOwnerSub)
        .status(status)
        .orderTypes(orderTypes)
        .pageRequest(pageRequest)
        .build();
  }
}
