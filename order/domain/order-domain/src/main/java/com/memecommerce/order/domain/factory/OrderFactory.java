package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import java.math.BigDecimal;
import java.time.Instant;

public class OrderFactory {

  public Order fromDraft(
      String orderId,
      OrderType orderType,
      String idempotencyKey,
      String targetId,
      long quantity,
      String orderedSub,
      String recipientName,
      String recipientAddress,
      String recipientPhoneNumber,
      String shippingMemo,
      long unitPrice,
      long totalPrice,
      Instant now) {
    return Order.builder()
        .id(orderId)
        .orderType(orderType)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
        .price(BigDecimal.valueOf(unitPrice))
        .status(OrderStatus.PREPARE)
        .quantity(quantity)
        .totalPrice(BigDecimal.valueOf(totalPrice))
        .orderedSub(orderedSub)
        .recipientName(recipientName)
        .recipientAddress(recipientAddress)
        .recipientPhoneNumber(recipientPhoneNumber)
        .shippingMemo(shippingMemo)
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .isDeleted(Boolean.FALSE)
        .build();
  }

  public Order prepared(Order before, Instant now) {
    return before.toBuilder()
        .status(OrderStatus.PAYMENT_PENDING)
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .isDeleted(Boolean.FALSE)
        .build();
  }
}
