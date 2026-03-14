package com.memecommerce.common.contract;

public final class ValidationAssert {

  private ValidationAssert() {}

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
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
    if (value == null) {
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
    }
    if (value <= 0L) {
      throw new IllegalArgumentException(fieldName + "는(은) 0보다 커야 합니다.");
    }
    return value;
  }

  public static String trimToNull(String v) {
    if (v == null) return null;
    String t = v.trim();
    return t.isEmpty() ? null : t;
  }

  public static boolean equalsTo(String fieldOne, String fieldTwo) {
    return fieldOne.equals(fieldTwo);
  }

  public static boolean equalsTo(Long fieldOne, Long fieldTwo) {
    return fieldOne.equals(fieldTwo);
  }
}