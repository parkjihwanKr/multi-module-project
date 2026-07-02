package com.memecommerce.order.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;
import java.util.Optional;

public enum OrderType {
  PRODUCT("PRODUCT"),
  EMOJI("EMOJI"),
  MEME_EMOJI("MEME_EMOJI"),
  PROMOTION("PROMOTION");

  private final String code;

  OrderType(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static OrderType from(String rawType) {
    if (rawType == null) return PRODUCT;

    String normalized = rawType.trim().toUpperCase(Locale.ROOT);
    if (normalized.isEmpty()) return PRODUCT;

    for (OrderType orderType : values()) {
      if (orderType.code.equals(normalized) || orderType.name().equals(normalized)) {
        return orderType;
      }
    }

    return PRODUCT;
  }

  public static Optional<OrderType> findByCodeOrName(String rawType) {
    if (rawType == null) return Optional.empty();

    String normalized = rawType.trim();
    if (normalized.isEmpty()) return Optional.empty();

    for (OrderType orderType : values()) {
      if (orderType.code.equalsIgnoreCase(normalized)
          || orderType.name().equalsIgnoreCase(normalized)) {
        return Optional.of(orderType);
      }
    }

    return Optional.empty();
  }
}
