package com.memecommerce.common.domain;

import java.util.List;

public final class DomainAssert {

  private DomainAssert() {}

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
    return value;
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    if (value == null)
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
    return value;
  }
}
