package com.memecommerce.order.api.converter;

import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.product.port.view.ProductSnapshotView;
import java.math.BigDecimal;

public class OrderApiConverter {
  private OrderApiConverter(){}

  public static OrderCreateSpec toCreateSpec(
      OrderRequestDto.CreateOneDto dto,
      String orderedNickname, ProductSnapshotView orderedProduct){
    return OrderCreateSpec.builder()
        .id(dto.getOrderId())
        .productId(dto.getProductId())
        .price(BigDecimal.valueOf(orderedProduct.getPrice()))
        .quantity(dto.getQuantity())
        .idempotencyKey(dto.getIdempotencyKey())
        .productStatus(orderedProduct.getStatus())
        .orderedNickname(orderedNickname)
        .build();
  }
}
