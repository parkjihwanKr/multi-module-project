package com.memecommerce.order.port.export.snapshot;

import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderSnapshot {
  private final String storageScope;
  private final List<Line> lines;
  private final Instant expiresAt;

  public record Line(
      String targetType,
      String targetId,
      long quantity,
      String cartItemId,
      String targetItemColor,
      String targetItemSize) {
    public Line(String targetType, String targetId, long quantity, String cartItemId) {
      this(targetType, targetId, quantity, cartItemId, null, null);
    }
  }

  private final String confirmKey;
  private final String confirmPaymentKey;
  private final String confirmProvider;
  private final String confirmCurrency;
  private final String id;
  private final String orderType;
  private final String idempotencyKey;
  private final BigDecimal price;
  private final BigDecimal totalPrice;
  private final String targetId;
  private final Long productQty;
  private final String status;
  private final String orderedSub;

  @Builder
  private OrderSnapshot(
      String id,
      String orderType,
      String idempotencyKey,
      BigDecimal price,
      BigDecimal totalPrice,
      String targetId,
      Long productQty,
      String status,
      String orderedSub,
      List<Line> lines,
      Instant expiresAt,
      String confirmKey,
      String confirmPaymentKey,
      String confirmProvider,
      String confirmCurrency, String storageScope) {
    this.storageScope = storageScope == null ? "GENERAL" : storageScope;
    this.confirmKey = confirmKey;
    this.confirmPaymentKey = confirmPaymentKey;
    this.confirmProvider = confirmProvider;
    this.confirmCurrency = confirmCurrency;
    this.lines = lines == null ? List.of() : List.copyOf(lines);
    this.expiresAt = expiresAt;
    this.id = id;
    this.orderType = orderType;
    this.idempotencyKey = idempotencyKey;
    this.price = price;
    this.totalPrice = totalPrice;
    this.targetId = targetId;
    this.productQty = productQty;
    this.status = status;
    this.orderedSub = orderedSub;
  }

  public static OrderSnapshot of(
      String id,
      String orderType,
      String idempotencyKey,
      BigDecimal price,
      BigDecimal totalPrice,
      String targetId,
      Long productQty,
      String status,
      String orderedSub) {
    return OrderSnapshot.builder()
        .id(id)
        .orderType(orderType)
        .idempotencyKey(idempotencyKey)
        .price(price)
        .totalPrice(totalPrice)
        .targetId(targetId)
        .productQty(productQty)
        .status(status)
        .orderedSub(orderedSub)
        .build();
  }

  public static OrderSnapshot from(Order order) {
    return OrderSnapshot.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .confirmKey(order.getConfirmKey())
        .confirmPaymentKey(order.getConfirmPaymentKey())
        .confirmProvider(order.getConfirmProvider())
        .confirmCurrency(order.getConfirmCurrency())
        .expiresAt(order.getExpiresAt())
        .lines(
            order.getLines().stream()
                .map(
                    line ->
                        new Line(
                            line.getTargetType().getCode(),
                            line.getTargetId(),
                            line.getQuantity(),
                            line.getCartItemId(),
                            line.getTargetItemColor(),
                            line.getTargetItemSize()))
                .toList())
        .idempotencyKey(order.getIdempotencyKey())
        .price(order.getPrice())
        .totalPrice(order.getTotalPrice())
        .targetId(order.getTargetId())
        .productQty(order.getQuantity())
        .status(order.getStatus().getCode())
        .storageScope(order.getStorageScope()).orderedSub(order.getOrderedSub())
        .build();
  }
}
