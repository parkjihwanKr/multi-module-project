package com.memecommerce.order.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.usecase.query.GetMyOrderPageType;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyItemOrderPageRequest {
  private final String sub;
  private final String status;
  private final List<OrderType> orderTypes;
  private final PageRequest pageRequest;

  @Builder
  private GetMyItemOrderPageRequest(
      String sub, String status, String type, PageRequest pageRequest) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = OrderAssert.normalizeStatusOrNull(status);
    this.orderTypes = GetMyOrderPageType.toOrderTypesOrNull(type);
    this.pageRequest = pageRequest;
  }

  public static GetMyItemOrderPageRequest of(
      String sub, String status, PageRequest pageRequest) {
    return new GetMyItemOrderPageRequest(sub, status, null, pageRequest);
  }

  public static GetMyItemOrderPageRequest of(
      String sub, String status, String type, PageRequest pageRequest) {
    return new GetMyItemOrderPageRequest(sub, status, type, pageRequest);
  }
}
