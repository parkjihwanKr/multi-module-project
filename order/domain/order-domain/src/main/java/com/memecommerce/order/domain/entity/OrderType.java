package com.memecommerce.order.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;
import java.util.Optional;

public enum OrderType {
  ORDER("ORDER"),
  PRODUCT("PRODUCT"),
  EMOJI("EMOJI"),
  MEME_EMOJI("MEME_EMOJI"),
  MEME_EMOJI_REGISTRATION("MEME_EMOJI_REGISTRATION"),
  PROMOTION_REGISTRATION("PROMOTION_REGISTRATION");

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

    String normalized = rawType.trim().toUpperCase(Locale.ROOT).replace('-', '_');
    if (normalized.isEmpty()) return PRODUCT;

    if ("PROMOTION".equals(normalized)) return PROMOTION_REGISTRATION;

    for (OrderType orderType : values()) {
      if (orderType.code.equals(normalized) || orderType.name().equals(normalized)) {
        return orderType;
      }
    }

    return PRODUCT;
  }

  public static Optional<OrderType> findByCodeOrName(String rawType) {
    if (rawType == null) return Optional.empty();

    String normalized = rawType.trim().replace('-', '_');
    if (normalized.isEmpty()) return Optional.empty();

    if ("PROMOTION".equalsIgnoreCase(normalized)) {
      return Optional.of(PROMOTION_REGISTRATION);
    }

    for (OrderType orderType : values()) {
      if (orderType.code.equalsIgnoreCase(normalized)
          || orderType.name().equalsIgnoreCase(normalized)) {
        return Optional.of(orderType);
      }
    }

    return Optional.empty();
  }
}
