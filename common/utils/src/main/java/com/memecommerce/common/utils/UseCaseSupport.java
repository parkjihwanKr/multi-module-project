package com.memecommerce.common.utils;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

public final class UseCaseSupport {
  private UseCaseSupport() {}

  public static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  public static String trimToNull(String value) {
    if (value == null) return null;

    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  public static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  public static <T> List<T> normalizeList(List<T> values) {
    return values == null ? Collections.emptyList() : values;
  }

  public static void assertNoBlankElements(String fieldName, List<String> list) {
    if (list == null || list.isEmpty()) {
      return;
    }

    for (String value : list) {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException(fieldName + " contains blank value");
      }
    }
  }
}
