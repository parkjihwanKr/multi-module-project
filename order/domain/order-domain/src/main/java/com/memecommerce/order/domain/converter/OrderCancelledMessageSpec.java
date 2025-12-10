package com.memecommerce.order.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderCancelledMessageSpec {
  private final String eventType;
  private final String productId;
  private final String orderId;
  private final String orderStatus;
  private final String reason;

  @Builder(toBuilder = true)
  private OrderCancelledMessageSpec(
      String eventType, String orderId, String orderStatus,
      String productId, String reason) {

    this.eventType = DomainAssert.requireNonBlank("eventType", eventType);
    this.orderId = DomainAssert.requireNonBlank("orderId", orderId);
    this.productId = DomainAssert.requireNonBlank("productId", productId);
    this.orderStatus = DomainAssert.requireNonBlank("orderStatus", orderStatus);

    if (!OrderStatus.isAllowedPaid(OrderStatus.from(this.orderStatus)))
      throw new IllegalArgumentException("'PAID' 상태만 허용 가능합니다.");

    this.reason = reason;
  }
}
