package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductRequest {

  private final String sub;
  private final String id;
  private final boolean flags;
  @Builder
  private ApproveRejectProductRequest(String sub, String id, boolean flags){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
  }

  public static ApproveRejectProductRequest of(
      String sub, String id, boolean flags){
    return ApproveRejectProductRequest.builder()
        .sub(sub)
        .id(id)
        .flags(flags)
        .build();
  }
}
