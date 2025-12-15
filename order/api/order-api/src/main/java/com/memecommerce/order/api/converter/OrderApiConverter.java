package com.memecommerce.order.api.converter;

import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.domain.converter.OrderCancelSpec;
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
        .price(orderedProduct.getPrice())
        .quantity(dto.getQuantity())
        .totalPrice(
            calcTotalPrice(orderedProduct.getPrice(), orderedProduct.getQuantity()))
        .productStatus(orderedProduct.getStatus())
        .idempotencyKey(dto.getIdempotencyKey())
        .orderedNickname(orderedNickname)
        .paymentKey(dto.getPaymentKey())
        .paymentMethod(dto.getPaymentMethod())
        .paymentProvider(dto.getPaymentProvider())
        .build();
  }

  public static OrderCancelSpec toCancelSpec(
      CancelOneDto dto, String orderedNickname,
      ProductSnapshotView orderedProduct) {
    return OrderCancelSpec.builder()
        .id(dto.getOrderId())
        .productId(dto.getProductId())
        .price(orderedProduct.getPrice())
        .quantity(dto.getQuantity())
        .totalPrice(
            calcTotalPrice(orderedProduct.getPrice(), orderedProduct.getQuantity()))
        .idempotencyKey(dto.getIdempotencyKey())
        .productStatus(orderedProduct.getStatus())
        .orderedNickname(orderedNickname)
        .reason(dto.getReason())
        .build();
  }

  private static BigDecimal calcTotalPrice(BigDecimal productPrice, Long productQuantity){
    return productPrice.multiply(BigDecimal.valueOf(productQuantity));
  }
}
