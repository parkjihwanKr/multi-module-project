package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetOrderRequest {

  private final String id;
  private final String sub;

  @Builder
  private GetOrderRequest(String id, String sub) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static GetOrderRequest of(String id, String sub) {
    return GetOrderRequest.builder().id(id).sub(sub).build();
  }
}
