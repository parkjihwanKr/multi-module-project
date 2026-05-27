package com.memecommerce.cart.api.converter;

import com.memecommerce.cart.api.dto.CartRequestDto.CreateOneDto;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;

public class CartApiConverter {
  private CartApiConverter(){}

  public static CreateCartItemRequest toCreateItemRequest(
      String sub, CreateOneDto dto) {
    return CreateCartItemRequest.of(
        sub, dto.getItemId(), dto.getItemType(), dto.getQuantity());
  }
}
