package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductRequest {

  private final String sub;
  private final String id;

  @Builder
  private ApproveRejectProductRequest(String sub, String id){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static ApproveRejectProductRequest of(String sub, String id){
    return ApproveRejectProductRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
