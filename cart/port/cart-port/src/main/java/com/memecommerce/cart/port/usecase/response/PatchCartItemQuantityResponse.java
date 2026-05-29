package com.memecommerce.cart.port.usecase.response;

import com.memecommerce.cart.domain.entity.Cart;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchCartItemQuantityResponse {

  @Builder
  public PatchCartItemQuantityResponse() {

  }

  public static PatchCartItemQuantityResponse from(Cart cart) {
    return PatchCartItemQuantityResponse.builder().build();
  }
}
