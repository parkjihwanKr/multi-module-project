package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Arrays;
import java.util.Locale;

public enum CommerceCatalogType {
  ALL("ALL"),
  PRODUCT("PRODUCT"),
  MEME_EMOJI("MEME_EMOJI"),
  EMOJI("EMOJI"),
  EMOJI_ITEM("EMOJI_ITEM");

  private final String code;

  CommerceCatalogType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static CommerceCatalogType fromSourceType(CommerceCatalogSourceType sourceType) {
    if (sourceType == null) {
      return ALL;
    }
    return fromCode(sourceType.getCode());
  }

  public static CommerceCatalogType fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Unsupported commerce catalog type: " + code);
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(type -> type.code.equals(normalizedCode))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unsupported commerce catalog type: " + code));
  }
}
