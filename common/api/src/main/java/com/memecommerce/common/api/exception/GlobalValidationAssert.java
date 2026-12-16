package com.memecommerce.common.api.exception;

import com.memecommerce.common.contract.ValidationAssert;

/** 플랫폼 입력 검증 결과를 공통 예외 계약으로 변환한다. */
public final class GlobalValidationAssert {
  private GlobalValidationAssert() {}

  public static String requireNonBlank(String fieldName, String value) {
    try {
      return ValidationAssert.requireNonBlank(fieldName, value);
    } catch (IllegalArgumentException e) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_REQUIRED_VALUE, e.getMessage(), e);
    }
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    try {
      return ValidationAssert.requireNonNull(fieldName, value);
    } catch (IllegalArgumentException e) {
      throw new GlobalCustomException(GlobalExceptionCode.INVALID_REQUIRED_VALUE, e.getMessage(), e);
    }
  }
}
