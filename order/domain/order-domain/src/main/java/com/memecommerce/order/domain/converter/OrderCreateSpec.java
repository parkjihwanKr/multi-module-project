package com.memecommerce.order.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderCreateSpec {

  private final String productId;
  private final BigDecimal price;       // 상품 하나 가격
  private final Long quantity;
  private final BigDecimal totalPrice;
  private final String productStatus;

  @Builder(toBuilder = true)
  private OrderCreateSpec(
      String productId, BigDecimal price, Long quantity,
      BigDecimal totalPrice, String productStatus) {

    this.productId = DomainAssert.requireNonBlank("productId", productId);
    this.price = DomainAssert.requireNonNull("price", price);
    this.quantity = DomainAssert.requireNonNull("quantity", quantity);
    this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);

    if (this.quantity <= 0)
      throw new IllegalArgumentException("quantity는 1 이상이어야 합니다.");

    if (!"ON_SALE".equals(this.productStatus))
      throw new IllegalArgumentException("판매 중이지 않은 상품을 주문할 수 없습니다.");

    // totalPrice 파라미터가 있더라도, 항상 price * quantity 기준으로 계산
    this.totalPrice = this.price.multiply(BigDecimal.valueOf(this.quantity));
  }
}
