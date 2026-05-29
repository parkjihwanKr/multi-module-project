package com.memecommerce.cart.port.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchCartItemQuantityRequest {

  private final String sub;
  private final String id;
  private final long quantity;

  @Builder
  private PatchCartItemQuantityRequest(String sub, String id, long quantity) {
    this.sub = sub;
    this.id = id;
    this.quantity = quantity;
  }

  public static PatchCartItemQuantityRequest of(
      String sub, String id, long quantity) {
    return PatchCartItemQuantityRequest.builder()
        .sub(sub)
        .id(id)
        .quantity(quantity)
        .build();
  }
}
