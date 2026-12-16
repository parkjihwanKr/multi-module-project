package com.memecommerce.order.app.refund.policy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RefundOrderPolicyImplV1Test {

  private final RefundOrderPolicyImplV1 policy = new RefundOrderPolicyImplV1();

  @Test
  void acceptsPaidAndShippedProducts() {
    assertDoesNotThrow(() -> policy.plan(request(), order(OrderStatus.PAID)));
    assertDoesNotThrow(() -> policy.plan(request(), order(OrderStatus.SHIPPING)));
  }

  @Test
  void acceptsCompletedButRejectsConfirmedOrder() {
    assertDoesNotThrow(() -> policy.plan(request(), order(OrderStatus.COMPLETED)));
    assertThrows(OrderCustomException.class, () -> policy.plan(request(), order(OrderStatus.CONFIRMED)));
  }

  private static RefundOrderRequest request() {
    return RefundOrderRequest.of(
        "user-1",
        "order-1",
        "PRODUCT",
        "product-1",
        "refund-key-1",
        "payment-key-1",
        "CUSTOMER_REQUEST");
  }

  private static Order order(OrderStatus status) {
    Instant now = Instant.parse("2026-09-22T00:00:00Z");
    return Order.builder()
        .id("order-1")
        .orderType(OrderType.PRODUCT)
        .targetId("product-1")
        .quantity(1L)
        .price(BigDecimal.valueOf(10_000L))
        .totalPrice(BigDecimal.valueOf(10_000L))
        .status(status)
        .orderedSub("user-1")
        .idempotencyKey("payment-key-1")
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .build();
  }
}
