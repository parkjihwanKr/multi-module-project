package com.memecommerce.cart.port.usecase.request;

import com.memecommerce.cart.domain.entity.CartItemType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCartItemRequest {
  private final String sub;
  private final String itemId;
  private final CartItemType itemType;
  private final Long quantity;

  @Builder
  public CreateCartItemRequest(
      String sub, String itemId, String itemType, Long quantity) {
    this.sub = sub;
    this.itemId = itemId;
    this.itemType = CartItemType.from(itemType);
    this.quantity = quantity;
  }

  public static CreateCartItemRequest of(
      String sub, String itemId, String itemType, Long quantity){
    return CreateCartItemRequest.builder()
        .sub(sub)
        .itemId(itemId)
        .itemType(itemType)
        .quantity(quantity)
        .build();
  }
}
