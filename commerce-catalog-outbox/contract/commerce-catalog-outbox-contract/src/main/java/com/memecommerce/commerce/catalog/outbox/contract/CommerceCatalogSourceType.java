package com.memecommerce.commerce.catalog.outbox.contract;

import java.util.Locale;

public enum CommerceCatalogSourceType {

  PRODUCT,
  MEME_EMOJI,
  EMOJI;

  public static CommerceCatalogSourceType fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException(
          "CommerceCatalogSourceType code must not be blank");
    }

    String normalizedCode =
        code.trim()
            .replace('-', '_')
            .toUpperCase(Locale.ROOT);

    try {
      return CommerceCatalogSourceType.valueOf(normalizedCode);
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException(
          "Unsupported CommerceCatalogSourceType code: " + code,
          exception);
    }
  }
}