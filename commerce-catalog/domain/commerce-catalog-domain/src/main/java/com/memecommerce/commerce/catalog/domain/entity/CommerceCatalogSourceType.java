package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Arrays;
import java.util.Locale;

public enum CommerceCatalogSourceType {
  PRODUCT("PRODUCT"),
  MEME_EMOJI("MEME_EMOJI"),
  EMOJI("EMOJI");

  private final String code;

  CommerceCatalogSourceType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static CommerceCatalogSourceType fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Unsupported commerce catalog source type: " + code);
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(type -> type.code.equals(normalizedCode))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unsupported commerce catalog source type: " + code));
  }
}
