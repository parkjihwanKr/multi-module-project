package com.memecommerce.order.port.usecase.command;

import com.memecommerce.order.domain.entity.OrderType;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;

@Builder
public record PrepareOrderLinesCommand(
    String id, BigDecimal totalPrice, long quantity, String orderedSub, String idempotencyKey,
    String recipientName, String recipientPhoneNumber, String recipientAddress, String shippingMemo,
    List<Line> lines) {
  public PrepareOrderLinesCommand { lines = List.copyOf(lines); }
  @Builder
  public record Line(OrderType targetType, String targetId, long quantity, BigDecimal unitPrice,
      BigDecimal totalPrice, String cartItemId, String targetItemColor, String targetItemSize,
      String reservationId, String sellerId) {
    public Line(OrderType targetType, String targetId, long quantity, BigDecimal unitPrice,
        BigDecimal totalPrice, String cartItemId, String targetItemColor, String targetItemSize,
        String reservationId) {
      this(targetType, targetId, quantity, unitPrice, totalPrice, cartItemId, targetItemColor, targetItemSize, reservationId, null);
    }
  }
}
