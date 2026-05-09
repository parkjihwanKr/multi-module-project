package com.memecommerce.common.infra.validator;

public final class InfraValidator {

  private InfraValidator() {}

  public static void requireNonBlankInfraField(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required.");
    }
  }

  public static void requireNonNullInfraField(String fieldName, Object value) {
    if (value == null) {
      throw new IllegalArgumentException(fieldName + " is required.");
    }
  }
}
