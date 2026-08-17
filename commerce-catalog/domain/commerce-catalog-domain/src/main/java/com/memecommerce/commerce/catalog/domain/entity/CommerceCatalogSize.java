package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Arrays;

public enum CommerceCatalogSize {
  S, M, L, XL, XXL;

  public String getCode() { return name(); }
  public static CommerceCatalogSize fromCode(String value) {
    if (value == null || value.isBlank()) return null;
    String normalized = "XLL".equalsIgnoreCase(value.trim()) ? "XXL" : value.trim();
    return Arrays.stream(values()).filter(v -> v.name().equalsIgnoreCase(normalized)).findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unsupported commerce catalog size: " + value));
  }
}
