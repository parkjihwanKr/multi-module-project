package com.memecommerce.common.contract.response;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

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
}
