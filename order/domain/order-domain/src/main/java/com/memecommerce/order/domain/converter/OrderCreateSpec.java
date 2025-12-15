package com.memecommerce.order.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderCreateSpec {

  private final String id;
  private final String productId;
  private final BigDecimal price;       // 상품 하나 가격
  private final Long quantity;
  private final BigDecimal totalPrice;
  private final String productStatus;
  private final String idempotencyKey;
  private final String orderedNickname;
  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;

  @Builder(toBuilder = true)
  private OrderCreateSpec(
      String id, String productId, BigDecimal price, Long quantity,
      BigDecimal totalPrice, String productStatus, String idempotencyKey,
      String orderedNickname, String paymentKey, String paymentProvider,
      String paymentMethod) {

    this.id = id;
    this.productId = DomainAssert.requireNonBlank("productId", productId);
    this.price = DomainAssert.requireNonNull("price", price);
    this.quantity = DomainAssert.requireNonNull("quantity", quantity);
    this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);
    this.idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.orderedNickname = DomainAssert.requireNonBlank("orderedNickname", orderedNickname);

    if (this.quantity <= 0)
      throw new IllegalArgumentException("quantity는 1 이상이어야 합니다.");

    if (!"ON_SALE".equals(this.productStatus))
      throw new IllegalArgumentException("판매 중이지 않은 상품을 주문할 수 없습니다.");

    // totalPrice 파라미터가 있더라도, 항상 price * quantity 기준으로 계산
    if(totalPrice.equals(this.price.multiply(BigDecimal.valueOf(this.quantity))))
      throw new OrderCustomException(OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);
    this.totalPrice = totalPrice;

    this.paymentKey = DomainAssert.requireNonBlank("paymentKey", paymentKey);
    this.paymentMethod = DomainAssert.requireNonBlank("paymentMethod", paymentMethod);
    this.paymentProvider = DomainAssert.requireNonBlank("paymentProvider", paymentProvider);

  }
}
