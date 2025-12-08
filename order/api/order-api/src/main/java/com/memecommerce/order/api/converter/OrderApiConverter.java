package com.memecommerce.order.api.converter;

import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import java.math.BigDecimal;

public class OrderApiConverter {
  private OrderApiConverter(){}

  public static OrderCreateSpec toCreateSpec(
      OrderRequestDto.CreateOneDto dto,
      String orderedNickname, Product orderedProduct){
    return OrderCreateSpec.builder()
        .id(dto.getOrderId())
        .productId(dto.getProductId())
        .price(orderedProduct.getPrice())
        .quantity(orderedProduct.getQuantity())
        .idempotencyKey(dto.getIdempotencyKey())
        .productStatus(orderedProduct.getStatus().getCode())
        .orderedNickname(orderedNickname)
        .build();
  }
}
