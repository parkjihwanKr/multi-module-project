package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.contract.support.OrderContractAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyItemOrderPageRequest {
  private final String sub;
  private final String status;
  private final List<String> orderTypeCodes;
  private final PageRequest pageRequest;

  @Builder
  private GetMyItemOrderPageRequest(
      String sub,
      String status,
      String type,
      PageRequest pageRequest) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = OrderContractAssert.normalizeCodeOrNull(status);
    this.orderTypeCodes = orderTypeCodesOf(type);
    this.pageRequest = pageRequest;
  }

  public static GetMyItemOrderPageRequest of(
      String sub,
      String status,
      PageRequest pageRequest) {
    return new GetMyItemOrderPageRequest(sub, status, null, pageRequest);
  }

  public static GetMyItemOrderPageRequest of(
      String sub,
      String status,
      String type,
      PageRequest pageRequest) {
    return new GetMyItemOrderPageRequest(sub, status, type, pageRequest);
  }

  private static List<String> orderTypeCodesOf(String rawType) {
    if (rawType == null || rawType.isBlank()) {
      return null;
    }

    return List.of(OrderContractAssert.normalizeCodeOrNull(rawType));
  }
}
