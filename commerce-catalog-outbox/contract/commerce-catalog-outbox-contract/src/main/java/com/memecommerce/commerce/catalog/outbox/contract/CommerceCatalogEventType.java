package com.memecommerce.commerce.catalog.outbox.contract;

import java.util.Locale;

public enum CommerceCatalogEventType {
  CREATED,
  UPDATED,
  REJECTED,
  APPROVED,
  RESTORED,
  DELETED;

  public static CommerceCatalogEventType fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException(
          "CommerceCatalogEventType code must not be blank");
    }

    try {
      return CommerceCatalogEventType.valueOf(
          code.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException(
          "Unsupported CommerceCatalogEventType code: " + code,
          exception);
    }
  }
}