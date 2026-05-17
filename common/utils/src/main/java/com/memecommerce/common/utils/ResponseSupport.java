package com.memecommerce.common.utils;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

public final class ResponseSupport {
  private ResponseSupport() {}

  public static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
