package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductDetailsRequest {

  private final String sub;
  private final String id;

  // sub가 null이여도 허용
  @Builder
  private GetProductDetailsRequest(String sub, String id) {
    this.sub = sub;
    this.id = ValidationAssert.requireNonBlank("id", id);
  }
  
  public static GetProductDetailsRequest of(String sub, String id) {
    return GetProductDetailsRequest.builder()
        .id(id)
        .sub(sub)
        .build();
  }
}
