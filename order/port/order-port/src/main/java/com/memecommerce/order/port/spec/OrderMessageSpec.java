package com.memecommerce.order.port.spec;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

public final class OrderMessageSpec {
  private OrderMessageSpec() {}

  /**
   * (기존 OrderPaidMessageSpec + OrderEventMessageSpec 역할)
   * - "Paid 이벤트"에 초점을 맞춘 메시지 스펙
   */
  @Getter
  public static final class Paid {
    private final String eventType;
    private final String orderId;
    private final String orderStatus;   // string으로 유지(기존과 호환), 내부 검증은 enum으로
    private final String productId;
    private final Long requestQuantity;
    private final BigDecimal totalPrice;
    private final BigDecimal price;
    private final Instant paidAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    @Builder(toBuilder = true)
    private Paid(
        String eventType, String orderId, String orderStatus,
        String productId, Long requestQuantity, BigDecimal totalPrice, BigDecimal price,
        Instant paidAt, Instant createdAt, Instant updatedAt) {

      this.eventType = DomainAssert.requireNonBlank("eventType", eventType);
      this.orderId = DomainAssert.requireNonBlank("orderId", orderId);
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.orderStatus = DomainAssert.requireNonBlank("orderStatus", orderStatus);

      this.price = DomainAssert.requireNonNull("price", price);
      this.totalPrice = DomainAssert.requireNonNull("totalPrice", totalPrice);
      this.requestQuantity = DomainAssert.requireNonNull("requestQuantity", requestQuantity);

      if (this.requestQuantity <= 0)
        throw new OrderCustomException(OrderExceptionCode.TOTAL_PRICE_IS_POSITIVE);
      if (this.totalPrice.compareTo(this.price) < 0)
        throw new OrderCustomException(OrderExceptionCode.TOTAL_PRICE_IS_GREATER_THAN_PRICE);
      if (!OrderStatus.from(this.orderStatus).equals(OrderStatus.PAID))
        throw new OrderCustomException(OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PAID);

      this.paidAt = paidAt;
      this.createdAt = createdAt;
      this.updatedAt = updatedAt;
    }
  }

  /**
   * (기존 OrderCancelledMessageSpec 대체)
   */
  @Getter
  public static final class Cancelled {
    private final String eventType;
    private final String productId;
    private final String orderId;
    private final String orderStatus; // string 유지
    private final String reason;

    @Builder(toBuilder = true)
    private Cancelled(
        String eventType, String orderId, String orderStatus,
        String productId, String reason) {

      this.eventType = DomainAssert.requireNonBlank("eventType", eventType);
      this.orderId = DomainAssert.requireNonBlank("orderId", orderId);
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.orderStatus = DomainAssert.requireNonBlank("orderStatus", orderStatus);
      this.reason = DomainAssert.requireNonBlank("reason", reason);

      if (!OrderStatus.from(this.orderStatus).equals(OrderStatus.CANCELLED))
        throw new OrderCustomException(OrderExceptionCode.ALLOWED_CANCELLED);
    }
  }
}
