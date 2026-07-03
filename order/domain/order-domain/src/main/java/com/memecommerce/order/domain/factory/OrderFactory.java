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
      long totalAmount,
      Instant now
  ) {
    return Order.builder()
        .id(orderId)
        .orderType(orderType)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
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
