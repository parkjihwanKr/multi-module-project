package com.memecommerce.common.api.utils;

import jakarta.validation.ConstraintViolation;
import java.util.Set;
import java.util.stream.Collectors;

public final class ValidationMessages {

  private ValidationMessages() {}

  public static String joinMessages(Set<? extends ConstraintViolation<?>> violations) {
    if (violations == null || violations.isEmpty()) {
      return "";
    }
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }

  // 필요하면 제네릭 버전도 가능
  public static <T> String joinMessagesTyped(Set<ConstraintViolation<T>> violations) {
    if (violations == null || violations.isEmpty()) {
      return "";
    }
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
