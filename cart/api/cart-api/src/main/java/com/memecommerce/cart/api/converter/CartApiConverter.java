package com.memecommerce.cart.api.converter;

import com.memecommerce.cart.api.dto.CartRequestDto.CreateOneDto;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.GetCartSummaryPageRequest;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.common.pagination.PageRequest;
import java.util.List;

public class CartApiConverter {
  private CartApiConverter(){}

  public static CreateCartItemRequest toCreateItemRequest(
      String sub, CreateOneDto dto) {
    return CreateCartItemRequest.of(
        sub, dto.getItemId(), dto.getItemType());
  }

  public static GetCartSummaryPageRequest toGetSummaryPageRequest(
      String sub, PageRequest pageRequest, String status){
    return GetCartSummaryPageRequest.of(sub, pageRequest, status);
  }

  public static HardDeleteCartRequest toHardDeleteRequest(
      String sub, List<String> idList){
    return HardDeleteCartRequest.of(sub, idList);
  }
}
