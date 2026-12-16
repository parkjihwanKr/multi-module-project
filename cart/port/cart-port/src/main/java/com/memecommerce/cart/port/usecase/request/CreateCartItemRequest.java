package com.memecommerce.cart.port.usecase.request;

import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCartItemRequest {
  private final String sub;
  private final String itemId;
  private final CartItemType itemType;

  @Builder
  public CreateCartItemRequest(
      String sub, String itemId, String itemType) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.itemId = ValidationAssert.requireNonBlank("itemId", itemId);
    this.itemType = CartItemType.from(
        ValidationAssert.requireNonBlank("itemType", itemType));
  }

  public static CreateCartItemRequest of(
      String sub, String itemId, String itemType){
    return CreateCartItemRequest.builder()
        .sub(sub)
        .itemId(itemId)
        .itemType(itemType)
        .build();
  }
}
