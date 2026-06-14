package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Order ?앹꽦/遺遺??낅뜲?댄듃???⑺넗由?
 * - ?꾨찓??Entity??Order留??뚭퀬, port Spec? ?꾪? 紐⑤Ⅸ??
 * - Service/port 怨꾩링?먯꽌 Spec ???먯떆 媛믪쑝濡???댁꽌 ?섍꺼以??
 */
public class OrderFactory {

  // OrderFactory ?대???異붽?
  public Order fromDraft(
      String orderId,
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
    return fromDraft(
        orderId,
        OrderType.PRODUCT,
        idempotencyKey,
        targetId,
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
    return Order.Builder.builder()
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
