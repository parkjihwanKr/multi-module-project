package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Arrays;

public enum CommerceCatalogColor {
  DEFAULT,
  BLACK, WHITE, GRAY, BEIGE, BROWN, NAVY, BLUE, RED, PINK, GREEN, YELLOW, ORANGE, PURPLE;

  public String getCode() { return name(); }
  public static CommerceCatalogColor fromCode(String value) {
    if (value == null || value.isBlank()) return BLACK;
    return Arrays.stream(values()).filter(v -> v.name().equalsIgnoreCase(value.trim())).findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unsupported commerce catalog color: " + value));
  }
}
