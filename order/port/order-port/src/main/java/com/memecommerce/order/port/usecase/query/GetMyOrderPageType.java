package com.memecommerce.order.port.usecase.query;

import com.memecommerce.order.domain.entity.OrderType;
import java.util.List;
import java.util.Locale;

public enum GetMyOrderPageType {
  PRODUCT(List.of(OrderType.PRODUCT)),
  EMOJI(List.of(OrderType.EMOJI)),
  MEME_EMOJI(List.of(OrderType.MEME_EMOJI)),
  EMOJI_ITEM(List.of(OrderType.EMOJI, OrderType.MEME_EMOJI));

  private final List<OrderType> orderTypes;

  GetMyOrderPageType(List<OrderType> orderTypes) {
    this.orderTypes = orderTypes;
  }

  public List<OrderType> getOrderTypes() {
    return orderTypes;
  }

  public static List<OrderType> toOrderTypesOrNull(String rawType) {
    if (rawType == null || rawType.isBlank()) {
      return null;
    }

    String normalized = rawType.trim().toUpperCase(Locale.ROOT);
    for (GetMyOrderPageType type : values()) {
      if (type.name().equals(normalized)) {
        return type.orderTypes;
      }
    }

    throw new IllegalArgumentException("지원하지 않는 주문 조회 type입니다: " + rawType);
  }
}
