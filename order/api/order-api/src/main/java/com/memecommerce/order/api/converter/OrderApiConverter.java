package com.memecommerce.order.api.converter;

import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.port.spec.OrderSpec;
import com.memecommerce.product.port.view.ProductSnapshotView;
import java.math.BigDecimal;

public class OrderApiConverter {
  private OrderApiConverter(){}

  public static OrderSpec.Create toCreateSpec(
      OrderRequestDto.CreateOneDto dto,
      String orderedNickname, ProductSnapshotView orderedProduct){
    return OrderSpec.Create.builder()
        .id(dto.getOrderId())
        .productId(dto.getProductId())
        .price(orderedProduct.getPrice())
        .quantity(dto.getQuantity())
        .totalPrice(
            calcTotalPrice(orderedProduct.getPrice(), dto.getQuantity()))
        .productStatus(orderedProduct.getStatus())
        .idempotencyKey(dto.getIdempotencyKey())
        .orderedNickname(orderedNickname)
        .paymentKey(dto.getPaymentKey())
        .paymentMethod(dto.getPaymentMethod())
        .paymentProvider(dto.getPaymentProvider())
        .build();
  }

  public static OrderSpec.Cancel toCancelSpec(
      CancelOneDto dto, String orderedNickname,
      ProductSnapshotView orderedProduct) {
    return OrderSpec.Cancel.builder()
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

  private static BigDecimal calcTotalPrice(
      BigDecimal productPrice, Long orderedProductQuantity){
    return productPrice.multiply(BigDecimal.valueOf(orderedProductQuantity));
  }
}
