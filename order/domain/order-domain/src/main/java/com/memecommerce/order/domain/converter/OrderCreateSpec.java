package com.memecommerce.order.domain.converter;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderCreateSpec {
  private String productId;
  private BigDecimal price;       // 상품 하나 가격
  private Long quantity;
  private BigDecimal totalPrice;  // 상품 x quantity 총 가격
  private String productStatus;

  @Builder(toBuilder = true)
  private OrderCreateSpec(
      String productId, BigDecimal price, Long quantity,
      BigDecimal totalPrice, String productStatus) {
    if(productId == null || productId.isEmpty())
      throw new IllegalArgumentException("productId는 필수 입력란입니다.");
    if(price == null)
      throw new IllegalArgumentException("price는 필수 입력란입니다.");
    if(quantity == null || quantity > 0)
      throw new IllegalArgumentException("quantity는 1 이상이어야 합니다.");
    if(!productStatus.equals("ON_SALE"))
      throw new IllegalArgumentException("판매 중이지 않은 상품을 주문할 수 없습니다.");
    this.productId = productId;
    this.price = price;
    this.quantity = quantity;
    this.totalPrice = price.multiply(BigDecimal.valueOf(quantity));
    this.productStatus = productStatus;
  }
}
