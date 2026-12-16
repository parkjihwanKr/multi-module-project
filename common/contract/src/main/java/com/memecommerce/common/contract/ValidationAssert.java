package com.memecommerce.common.contract;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ValidationAssert {

  private ValidationAssert() {}

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
    }
    return value;
  }

  public static int requireRating(String fieldName, int value) {
    if (value < 1 || value > 5) {
      throw new IllegalArgumentException(fieldName + "은(는) 1점부터 5점까지 입력해야 합니다.");
    }
    return value;
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    if (value == null) {
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
    }
    return value;
  }

  public static Long requirePositive(String fieldName, Long value) {
    requireNonNull(fieldName, value);
    if (value <= 0L) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static long requirePositive(String fieldName, long value) {
    if (value <= 0L) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static BigDecimal requirePositive(String fieldName, BigDecimal value) {
    requireNonNull(fieldName, value);
    if (value.signum() <= 0) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static Long requirePositiveIfPresent(String fieldName, Long value) {
    if (value == null) {
      return null;
    }
    if (value <= 0L) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static BigDecimal requirePositiveIfPresent(String fieldName, BigDecimal value) {
    if (value == null) {
      return null;
    }
    if (value.signum() <= 0) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static BigDecimal requireNonNegative(String fieldName, BigDecimal value) {
    requireNonNull(fieldName, value);
    if (value.signum() < 0) {
      throw new IllegalArgumentException(fieldName + "는(은) 0 이상이어야 합니다.");
    }
    return value;
  }

  public static Long requireNonNegative(String fieldName, Long value) {
    requireNonNull(fieldName, value);
    if (value < 0L) {
      throw new IllegalArgumentException(fieldName + "는(은) 0 이상이어야 합니다.");
    }
    return value;
  }

  public static BigDecimal requireLessThanOrEqual(
      String fieldName, BigDecimal value, BigDecimal maxValue) {
    requireNonNull(fieldName, value);
    requireNonNull("maxValue", maxValue);

    if (value.compareTo(maxValue) > 0) {
      throw new IllegalArgumentException(fieldName + "는(은) " + maxValue + " 이하여야 합니다.");
    }

    return value;
  }

  public static Long requireLessThanOrEqual(String fieldName, Long value, Long maxValue) {
    requireNonNull(fieldName, value);
    requireNonNull("maxValue", maxValue);

    if (value > maxValue) {
      throw new IllegalArgumentException(fieldName + "는(은) " + maxValue + " 이하여야 합니다.");
    }

    return value;
  }

  public static String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  public static <T> List<T> normalizeList(List<T> values) {
    return values == null ? Collections.emptyList() : values;
  }

  public static void requireNoBlankElements(String fieldName, List<String> list) {
    if (list == null || list.isEmpty()) {
      return;
    }

    for (String value : list) {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException(fieldName + "에는 빈 값이 포함될 수 없습니다.");
      }
    }
  }

  public static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(fieldName + " must not be blank");
    return value;
  }

  public static void requireTrue(boolean expression, String message) {
    if (!expression) {
      throw new IllegalArgumentException(message);
    }
  }

  public static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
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

  public static BigDecimal requirePositivePrice(String price) {
    String normalizedPrice = requireNonBlank("price", price);
    final BigDecimal parsedPrice;
    try {
      parsedPrice = new BigDecimal(normalizedPrice);
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException("price는 유효한 숫자 형식이어야 합니다.", exception);
    }
    return requirePositive("price", parsedPrice);
  }

  public static Instant requireInstant(String fieldName, String value) {
    String normalizedValue = ValidationAssert.requireNonBlank(fieldName, value);

    try {
      return Instant.parse(normalizedValue);
    } catch (DateTimeParseException exception) {
      throw new IllegalArgumentException(
          fieldName + "은 yyyy-MM-dd'T'HH:mm:ss'Z' 형식이어야 합니다.");
    }
  }

  public static void validateSalePeriod(Instant saleStartAt, Instant saleEndAt) {
    if (!saleEndAt.isAfter(saleStartAt)) {
      throw new IllegalArgumentException("판매 종료일은 판매 시작일보다 이후여야 합니다.");
    }
  }

  public static ValidationErrors collect(ValidationStep... steps) {
    ValidationErrors errors = new ValidationErrors();

    if (steps == null) {
      return errors;
    }

    for (ValidationStep step : steps) {
      if (step == null) {
        continue;
      }

      try {
        step.validate();
      } catch (RuntimeException re) {
        errors.add(re.getMessage());
      }
    }

    return errors;
  }

  public static final class ValidationErrors {
    private final List<String> messages = new ArrayList<>();

    private void add(String message) {
      if (message == null || message.isBlank()) {
        return;
      }
      messages.add(message);
    }

    public boolean hasErrors() {
      return !messages.isEmpty();
    }

    public List<String> messages() {
      return Collections.unmodifiableList(messages);
    }

    public String joinedMessage() {
      return String.join(", ", messages);
    }

    public void merge(ValidationErrors other) {
      if (other == null || other.messages.isEmpty()) {
        return;
      }
      this.messages.addAll(other.messages);
    }
  }
}
