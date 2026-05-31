package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductDetailsRequest {

  private final String sub;
  private final String id;

  @Builder
  private GetProductDetailsRequest(String sub, String id) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }
  
  public static GetProductDetailsRequest of(String sub, String id) {
    return GetProductDetailsRequest.builder()
        .id(id)
        .sub(sub)
        .build();
  }
    
}
