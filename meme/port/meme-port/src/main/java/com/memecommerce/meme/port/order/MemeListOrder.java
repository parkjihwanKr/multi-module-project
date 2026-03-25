package com.memecommerce.meme.port.order;

import lombok.Getter;

public enum MemeListOrder {
  LATEST("LATEST"),
  OLDEST("OLDEST");

  @Getter
  public final String code;
  MemeListOrder(String code) {
    this.code = code;
  }

  public static MemeListOrder from(String value) {
    String normalized = value == null ? null : value.trim().toUpperCase();
    if (normalized == null || normalized.isEmpty()) {
      return LATEST;
    }
    return switch (normalized) {
      case "LATEST" -> LATEST;
      case "OLDEST" -> OLDEST;
      default -> throw new IllegalArgumentException("Unsupported order: " + value);
    };
  }
}