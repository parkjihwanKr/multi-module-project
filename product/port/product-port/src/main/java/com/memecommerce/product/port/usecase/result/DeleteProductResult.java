package com.memecommerce.product.port.usecase.result;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteProductResult {

  private final String productId;
  private final boolean success;
  public static DeleteProductResult ok(String productId){
    return DeleteProductResult.builder()
        .productId(productId)
        .success(true)
        .build();
  }

  public static DeleteProductResult fail(){
    return DeleteProductResult.builder().success(false).build();
  }
}
