package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteRestoreOrderRequest {
  private final String id;
  private final String sub;
  private final boolean flag;

  @Builder
  private DeleteRestoreOrderRequest(String id, String sub, boolean flag){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.flag = flag;
  }

  public static DeleteRestoreOrderRequest of(String id, String sub, boolean flag){
    return DeleteRestoreOrderRequest.builder()
        .id(id)
        .sub(sub)
        .flag(flag)
        .build();
  }
}
