package com.memecommerce.product.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum ProductCategory {
  MEME_EMOJI("MEME_EMOJI"),
  EMOJI("EMOJI"),
  ETC("ETC");

  private final String code;

  ProductCategory(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return this.code;
  }

  @JsonCreator
  public static ProductCategory from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    return switch (normalized) {
      case "MEMEEMOJI", "MEME_EMOJI" -> MEME_EMOJI;
      case "EMOJI" -> EMOJI;
      case "ETC" -> ETC;
      default -> throw new IllegalArgumentException("Unknown product category: " + value);
    };
  }
}
