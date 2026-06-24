package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteProductRequest {
  private final String id;
  private final String userSub;
  private final boolean flags;

  @Builder
  private DeleteProductRequest(String id, String userSub, boolean flags){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.flags = flags;
  }

  public static DeleteProductRequest of(String id, String userSub, boolean flags){
    return DeleteProductRequest.builder()
        .id(id)
        .userSub(userSub)
        .flags(flags)
        .build();
  }
}
