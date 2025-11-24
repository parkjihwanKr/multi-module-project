package com.memecommerce.order.domain.converter;

import com.memecommerce.order.domain.entity.OrderStatus;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderPaymentSpec {
  private final String orderId;
  private final String productId;
  private final BigDecimal totalPrice;
  private final OrderStatus status;

  @Builder(toBuilder = true)
  private OrderPaymentSpec(
      String orderId, String productId,
      BigDecimal totalPrice, OrderStatus status) {
    if(productId == null || productId.isEmpty())
      throw new IllegalArgumentException("productId는 필수 입력란입니다.");
    if(orderId == null || orderId.isEmpty())
      throw new IllegalArgumentException("orderId는 필수 입력란입니다.");
    if(totalPrice == null)
      throw new IllegalArgumentException("totalPrice 필수 입력란입니다.");
    if(OrderStatus.isAllowedPaid(status))
      throw new IllegalArgumentException(
          "현재 주문 내역은 완료된 상태이거나, 거절된 상태임으로 주문을 하실 수 없습니다.");
    this.orderId = orderId;
    this.productId = productId;
    this.totalPrice =totalPrice;
    this.status = status;
  }
}
