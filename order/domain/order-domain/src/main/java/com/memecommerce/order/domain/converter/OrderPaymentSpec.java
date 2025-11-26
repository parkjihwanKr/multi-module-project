package com.memecommerce.order.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderPaymentSpec {

  private final String orderId;
  private final String productId;
  private final BigDecimal totalPrice;

  @Builder(toBuilder = true)
  private OrderPaymentSpec(String orderId, String productId, BigDecimal totalPrice) {
    this.productId = DomainAssert.requireNonBlank("productId", productId);
    this.orderId = DomainAssert.requireNonBlank("orderId", orderId);
    this.totalPrice = DomainAssert.requireNonNull("totalPrice", totalPrice);
  }
}
