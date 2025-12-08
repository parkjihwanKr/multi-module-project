package com.memecommerce.order.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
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

    if(requestQuantity > 0)
      throw new OrderCustomException(OrderExceptionCode.TOTAL_PRICE_IS_POSITIVE);
    if (this.totalPrice.longValue() < this.price.longValue())
      throw new OrderCustomException(OrderExceptionCode.TOTAL_PRICE_IS_GREATER_THAN_PRICE);

    if (!OrderStatus.isAllowedPaid(OrderStatus.from(this.orderStatus)))
      throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PAID);

    this.requestQuantity = requestQuantity;
    this.paidAt = paidAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
