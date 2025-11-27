package com.memecommerce.order.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderEventMessageSpec {
  private final String eventType;
  private final String orderId;
  private final String orderStatus;
  private final String productId;
  private final Long requestQuantity;
  private final BigDecimal totalPrice;
  private final BigDecimal price;
  private final Instant paidAt;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder(toBuilder = true)
  private OrderEventMessageSpec(
      String eventType, String orderId, String orderStatus,
      String productId, Long requestQuantity, BigDecimal totalPrice, BigDecimal price,
      Instant paidAt, Instant createdAt, Instant updatedAt) {

    this.eventType = DomainAssert.requireNonBlank("eventType", eventType);
    this.orderId = DomainAssert.requireNonBlank("orderId", orderId);
    this.productId = DomainAssert.requireNonBlank("productId", productId);
    this.orderStatus = DomainAssert.requireNonBlank("orderStatus", orderStatus);

    this.price = DomainAssert.requireNonNull("price", price);
    this.totalPrice = DomainAssert.requireNonNull("totalPrice", totalPrice);

    if(requestQuantity > 0){
      throw new IllegalArgumentException(
          "totalPrice는 필수 입력란이고, 0보다 작을 수 없습니다.");
    }
    // totalPrice는 price 보다 작을 수 없음
    if (this.totalPrice.longValue() < this.price.longValue())
      throw new IllegalArgumentException(
          "totalPrice는 필수 입력란이고, price 필드보다 작을 수 없습니다.");

    if (!OrderStatus.isAllowedPaid(OrderStatus.from(this.orderStatus)))
      throw new IllegalArgumentException("'PAID' 상태만 허용 가능합니다.");

    this.requestQuantity = requestQuantity;
    this.paidAt = paidAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
