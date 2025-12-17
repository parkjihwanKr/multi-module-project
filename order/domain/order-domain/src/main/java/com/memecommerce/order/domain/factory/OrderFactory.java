package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.converter.OrderCancelSpec;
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

  public Order from(String productId){
    final Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(UUID.randomUUID().toString())
        .productId(productId)
        .idempotencyKey(UUID.randomUUID().toString())
        .status(OrderStatus.PREPARE)              // 주문 접수
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Order from(Order saved, OrderCreateSpec spec) {
    final Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(saved.getId())
        .productId(saved.getProductId())
        .price(saved.getPrice())
        .idempotencyKey(saved.getIdempotencyKey())
        .totalPrice(spec.getTotalPrice())
        .quantity(spec.getQuantity())
        .status(OrderStatus.CONFIRMED)              // 주문 확인, 주문 배송 등등의 처리
        .updatedAt(now)
        .paymentKey(spec.getPaymentKey())
        .paymentMethod(spec.getPaymentMethod())
        .paymentProvider(spec.getPaymentProvider())
        .build();
  }

  public Order from(Order saved, OrderCancelSpec spec) {
    final Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(spec.getId())
        .price(spec.getPrice())
        .idempotencyKey(spec.getIdempotencyKey())
        .totalPrice(spec.getTotalPrice())
        .quantity(spec.getQuantity())
        .status(OrderStatus.CANCELLED)              // 주문 확인, 주문 배송 등등의 처리
        .updatedAt(now)
        .build();
  }

  public Order toCreatePartial(Order completed, OrderCreateSpec spec) {
    final Instant now = Instant.now(clock);

    // DB 반영용 partial: "바뀌는 필드만" 채운다 (ignoreNulls(true)와 짝)
    return Order.Builder.builder()
        .id(completed.getId())                    // PK 필수
        .status(OrderStatus.CONFIRMED)            // 서버가 결정
        .totalPrice(spec.getTotalPrice())
        .quantity(spec.getQuantity())
        .paidAt(now)
        .updatedAt(now)
        .paymentKey(spec.getPaymentKey())
        .paymentProvider(spec.getPaymentProvider())
        .paymentMethod(spec.getPaymentMethod())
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

  public Order toCancelledPartial(Order current){
    final Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(current.getId())
        .status(OrderStatus.CANCELLED)     // 도메인 규칙에 따라 서버에서 결정
        .updatedAt(now)
        .build();
  }

  public static Order toCreateUpdate(Order prepared, OrderCreateSpec spec, Instant now) {
    Order.Builder b = new Order.Builder()
        .id(prepared.getId())
        .productId(prepared.getProductId())
        .price(prepared.getPrice())
        .totalPrice(prepared.getTotalPrice())
        .quantity(prepared.getQuantity())
        .status(prepared.getStatus())
        .createdAt(prepared.getCreatedAt())
        .updatedAt(prepared.getUpdatedAt())
        .paidAt(prepared.getPaidAt())
        .ver(prepared.getVer())
        .orderedNickname(prepared.getOrderedNickname())
        .productOwnerNickname(prepared.getProductOwnerNickname())
        .idempotencyKey(prepared.getIdempotencyKey())
        .paymentKey(prepared.getPaymentKey())
        .paymentProvider(prepared.getPaymentProvider())
        .paymentMethod(prepared.getPaymentMethod());

    b.status(OrderStatus.CONFIRMED);
    b.updatedAt(now);

    // 결제 정보 overwrite (spec에 있는 것만)
    b.paymentKey(spec.getPaymentKey());
    b.paymentProvider(spec.getPaymentProvider());
    b.paymentMethod(spec.getPaymentMethod());

    // paidAt 정책: confirm 시점에 찍을 거면
    // b.paidAt(now);

    return b.build();
  }
}
