package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public class OrderFactory {
  private final Clock clock;

  public OrderFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public static Order from(OrderCreateSpec spec) {
    // Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(UUID.randomUUID().toString())
        .price(spec.getPrice())
        .totalPrice(spec.getTotalPrice())
        .status(OrderStatus.PAYMENT_PENDING)              // 주문 접수
        .build();
  }
}
