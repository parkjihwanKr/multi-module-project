package com.memecommerce.promotion.api.parser;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Map;

public final class PromotionApiParser {

  private PromotionApiParser() {}

  public static Instant parseInstant(String value) {
    if (value == null || value.isBlank()) return null;

    try {
      return Instant.parse(value.trim()).truncatedTo(ChronoUnit.MINUTES);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException();
    }
  }

  public static BigDecimal parseBigDecimal(String value) {
    if (value == null || value.isBlank()) return null;

    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException();
    }
  }

  public static ZoneId parseTimeZone(String value) {
    if (value == null || value.isBlank()) return null;
    try {
      return ZoneId.of(value.trim());
    } catch (RuntimeException e) {
      throw new IllegalArgumentException();
    }
  }

  public static Long parseLong(String value) {
    if (value == null || value.isBlank()) return null;

    try {
      return Long.parseLong(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException();
    }
  }

  public static void validatePeriod(Instant startAt, Instant endAt) {
    if (startAt == null || endAt == null) return;

    if (!startAt.isBefore(endAt)) {
      throw new IllegalArgumentException();
    }
  }

  public static String stringValue(Map<String, Object> event, String fieldName) {
    Object value = event.get(fieldName);
    return value instanceof String text ? text : null;
  }
}
