package com.memecomerce.order.domain.factory;

import com.memecomerce.order.domain.converter.OrderCreateSpec;
import com.memecomerce.order.domain.entity.Order;
import com.memecomerce.order.domain.entity.OrderStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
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
