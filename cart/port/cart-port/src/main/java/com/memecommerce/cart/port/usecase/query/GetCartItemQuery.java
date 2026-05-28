package com.memecommerce.cart.port.usecase.query;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCartItemQuery {
  private final String id;
  private final String sub;

  @Builder
  private GetCartItemQuery(String id, String sub) {
    this.id = id;
    this.sub = sub;
  }

  public static GetCartItemQuery of(String id, String sub) {
    return GetCartItemQuery.builder()
        .id(id)
        .sub(sub)
        .build();
  }
}
