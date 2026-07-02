package com.memecommerce.order.contract.support;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.Locale;

public final class OrderContractAssert {
  private OrderContractAssert() {}

  public static String requireIdempotencyKey(String fieldName, String rawIdempotencyKey) {
    return ValidationAssert.requireNonBlank(fieldName, rawIdempotencyKey).trim();
  }

  public static long requirePositiveQuantity(long quantity) {
    if (quantity <= 0L) {
      throw new IllegalArgumentException("quantity must be positive");
    }
    return quantity;
  }

  public static Long requirePositiveQuantity(String fieldName, Long quantity) {
    ValidationAssert.requireNonNull(fieldName, quantity);
    if (quantity <= 0L) {
      throw new IllegalArgumentException(fieldName + " must be positive");
    }
    return quantity;
  }

  public static String normalizeCodeOrNull(String rawValue) {
    if (rawValue == null) return null;
    String trimmed = rawValue.trim();
    if (trimmed.isEmpty()) return null;
    return trimmed.toUpperCase(Locale.ROOT).replace('-', '_');
  }

  public static String normalizeType(String fieldName, String rawType) {
    return ValidationAssert.requireNonBlank(fieldName, rawType)
        .trim()
        .toUpperCase(Locale.ROOT)
        .replace('-', '_');
  }

  public static String trimToNull(String value) {
    if (value == null) return null;
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
