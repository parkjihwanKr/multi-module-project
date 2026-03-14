package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Order 생성/부분 업데이트용 팩토리.
 * - 도메인 Entity인 Order만 알고, port Spec은 전혀 모른다.
 * - Service/port 계층에서 Spec → 원시 값으로 풀어서 넘겨준다.
 */
public class OrderFactory {
  private final Clock clock;

  public OrderFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  /**
   * PREPARE 단계 주문 초안 생성.
   */
  public Order from(
      String productId, BigDecimal productPrice, Long productQuantity, String orderedSub) {
    Instant now = Instant.now(clock);
    return Order.Builder.builder()
        .id(UUID.randomUUID().toString())
        .idempotencyKey(UUID.randomUUID().toString())
        .productId(productId)
        .status(OrderStatus.PREPARE)
        .price(productPrice)
        .quantity(productQuantity)
        .orderedSub(orderedSub)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(Boolean.FALSE)
        .build();
  }

  // OrderFactory 내부에 추가
  public Order fromDraft(
      String orderId,
      String idempotencyKey,
      String productId,
      long quantity,
      String orderedSub,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo
  ) {
    Instant now = Instant.now(clock);

    return Order.Builder.builder()
        .id(orderId)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .status(OrderStatus.PREPARE)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .recipientName(recipientName)
        .recipientAddress(recipientAddress)
        .recipientPhoneNumber(recipientPhoneNumber)
        .shippingMemo(shippingMemo)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(Boolean.FALSE)
        .build();
  }

  /**
   * PREPARE 상태의 주문을 결제 완료(PAID) 상태로 전이시킬 때 사용할 partial 엔티티.
   *
   * @param prepared      기존 PREPARE 주문 엔티티
   * @param totalPrice    결제 총액
   * @param quantity      주문 수량
   * @param paymentKey    결제 키
   * @param paymentProvider 결제 프로바이더(TOSS 등)
   * @param paymentMethod 결제 수단(CARD 등)
   */
  public Order toPaidFromPrepare(
      Order prepared, BigDecimal totalPrice, long quantity,
      String paymentKey, String paymentProvider, String paymentMethod) {
    Instant now = Instant.now(clock);
    return Order.Builder.builder()
        .id(prepared.getId())
        .productId(prepared.getProductId())
        .orderedSub(prepared.getOrderedSub())
        .price(prepared.getPrice())
        .status(OrderStatus.PAID)
        .totalPrice(totalPrice)
        .quantity(quantity)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .ver(prepared.getVer())
        .paidAt(now)
        .updatedAt(now)
        .isDeleted(Boolean.FALSE)
        .build();
  }

  /**
   * markPaid(...) 같은 “결제 완료만 찍는” 용 partial Order.
   *
   * @param current 현재 주문
   * @param paidAt  결제 승인 시각(null이면 now 사용)
   */
  public Order toPaidPartial(Order current, Instant paidAt) {
    Instant now = paidAt != null ? paidAt : Instant.now();
    return Order.Builder.builder()
        .id(current.getId())
        .status(OrderStatus.PAID)
        .paidAt(now)
        .updatedAt(now)
        .build();
  }

  /**
   * 취소 처리용 partial Order.
   *
   * @param current      현재 주문
   * @param cancelReason 취소 사유
   * @param cancelledAt  취소 시각(null이면 now 사용)
   * @param now          업데이트 시각
   */
  public Order toCancelledPartial(
      Order current, String cancelReason, Instant cancelledAt, Instant now) {
    return Order.Builder.builder()
        .id(current.getId())
        .status(OrderStatus.CANCELLED)
        .cancelReason(OrderTerminationReason.fromCode(cancelReason))
        .cancelledAt(cancelledAt != null ? cancelledAt : now)
        .updatedAt(now)
        .build();
  }

  public Order overwriteOnPrepare(
      Order current, BigDecimal newPrice, long newQuantity, String recipientName,
      String recipientAddress, String recipientPhoneNumber, String shippingMemo) {
    Instant now = Instant.now(clock);
    BigDecimal total = newPrice.multiply(BigDecimal.valueOf(newQuantity));

    return Order.Builder.builder()
        .id(current.getId())
        .productId(current.getProductId())
        .orderedSub(current.getOrderedSub())
        .price(newPrice)
        .quantity(newQuantity)
        .totalPrice(total)
        .status(current.getStatus()) // PREPARE 유지
        .ver(current.getVer())
        .idempotencyKey(current.getIdempotencyKey())
        .createdAt(current.getCreatedAt())
        .recipientName(recipientName)
        .recipientAddress(recipientAddress)
        .recipientPhoneNumber(recipientPhoneNumber)
        .shippingMemo(shippingMemo)
        .updatedAt(now)
        .build();
  }

  public Order toSoftDeleted(Order partial, boolean isDeleted){
    Instant now = Instant.now(clock);
    return partial.toBuilder()
        .isDeleted(isDeleted)
        .ver(partial.getVer())
        .updatedAt(now)
        .build();
  }
}
