package com.memecommerce.order.api.converter;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.product.domain.entity.Product;

public class OrderApiConverter {
  private OrderApiConverter(){}

  public static OrderCreateSpec toCreateSpec(
      OrderRequestDto.CreateOneDto dto, String orderedNickname, Product orderedProduct){
    return OrderCreateSpec.builder().build();
  }
}
