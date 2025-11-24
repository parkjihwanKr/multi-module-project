package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.converter.OrderPaymentSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class OrderFactory {
  private final Clock clock;

  public OrderFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public Order from(OrderCreateSpec spec) {
    final Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(UUID.randomUUID().toString())
        .price(spec.getPrice())
        .totalPrice(spec.getTotalPrice())
        .status(OrderStatus.PAYMENT_PENDING)              // 주문 접수
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Order toPaidPartial(Order current, OrderPaymentSpec spec){
    final Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(current.getId())
        .status(OrderStatus.PAID)     // 도메인 규칙에 따라 서버에서 결정
        .paidAt(now)                  // PaymentSpec 의 시간 사용
        .updatedAt(now)
        .build();
  }

}
