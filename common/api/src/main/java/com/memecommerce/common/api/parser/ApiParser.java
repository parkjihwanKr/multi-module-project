package com.memecommerce.common.api.parser;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;

public final class ApiParser {

  private ApiParser() {}

  public static Instant parseInstant(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    try {
      return Instant.parse(value.trim());
    } catch (DateTimeParseException e) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_INSTANT_FORMAT, e);
    }
  }

  public static Instant parseRequiredInstant(String value) {
    if (value == null || value.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_REQUIRED_VALUE);
    }

    return parseInstant(value);
  }

  public static BigDecimal parseBigDecimal(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_BIG_DECIMAL_FORMAT, e);
    }
  }

  public static BigDecimal parseRequiredBigDecimal(String value) {
    if (value == null || value.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_REQUIRED_VALUE);
    }

    return parseBigDecimal(value);
  }

  public static BigDecimal parseNonNegativeBigDecimal(String value) {
    BigDecimal result = parseBigDecimal(value);

    if (result == null) {
      return null;
    }

    if (result.signum() < 0) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_NEGATIVE_NUMBER);
    }

    return result;
  }

  public static BigDecimal parseRequiredNonNegativeBigDecimal(String value) {
    BigDecimal result = parseRequiredBigDecimal(value);

    if (result.signum() < 0) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_NEGATIVE_NUMBER);
    }

    return result;
  }

  public static Long parseLong(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    try {
      return Long.parseLong(value.trim());
    } catch (NumberFormatException e) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_LONG_FORMAT, e);
    }
  }

  public static Long parseRequiredLong(String value) {
    if (value == null || value.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_REQUIRED_VALUE);
    }

    return parseLong(value);
  }

  public static Long parseNonNegativeLong(String value) {
    Long result = parseLong(value);

    if (result == null) {
      return null;
    }

    if (result < 0) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_NEGATIVE_NUMBER);
    }

    return result;
  }

  public static Long parseRequiredNonNegativeLong(String value) {
    Long result = parseRequiredLong(value);

    if (result < 0) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_NEGATIVE_NUMBER);
    }

    return result;
  }

  public static void validatePeriod(Instant startAt, Instant endAt) {
    if (startAt == null || endAt == null) {
      return;
    }

    if (!startAt.isBefore(endAt)) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_PERIOD);
    }
  }

  public static void validateRequiredPeriod(Instant startAt, Instant endAt) {
    if (startAt == null || endAt == null) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_REQUIRED_VALUE);
    }

    validatePeriod(startAt, endAt);
  }
}