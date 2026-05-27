package com.memecommerce.cart.api.converter;

import com.memecommerce.cart.api.dto.CartRequestDto.CreateOneDto;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.GetCartSummaryPageRequest;
import com.memecommerce.common.pagination.PageRequest;

public class CartApiConverter {
  private CartApiConverter(){}

  public static CreateCartItemRequest toCreateItemRequest(
      String sub, CreateOneDto dto) {
    return CreateCartItemRequest.of(
        sub, dto.getItemId(), dto.getItemType(), dto.getQuantity());
  }

  public static GetCartSummaryPageRequest toGetSummaryPageRequest(
      String sub, PageRequest pageRequest){
    return GetCartSummaryPageRequest.of(sub, pageRequest);
  }
}
