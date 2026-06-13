package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Order 생성/부분 업데이트용 팩토리.
 * - 도메인 Entity인 Order만 알고, port Spec은 전혀 모른다.
 * - Service/port 계층에서 Spec → 원시 값으로 풀어서 넘겨준다.
 */
public class OrderFactory {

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
      String shippingMemo,
      long totalAmount,
      Instant now
  ) {
    return fromDraft(
        orderId,
        OrderType.PRODUCT,
        idempotencyKey,
        productId,
        quantity,
        orderedSub,
        recipientName,
        recipientAddress,
        recipientPhoneNumber,
        shippingMemo,
        totalAmount,
        now);
  }

  public Order fromDraft(
      String orderId,
      OrderType orderType,
      String idempotencyKey,
      String productId,
      long quantity,
      String orderedSub,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo,
      long totalAmount,
      Instant now
  ) {
    return Order.Builder.builder()
        .id(orderId)
        .orderType(orderType)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .price(BigDecimal.valueOf(totalAmount))
        .status(OrderStatus.PREPARE)
        .quantity(quantity)
        .totalPrice(BigDecimal.valueOf(totalAmount))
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
}
