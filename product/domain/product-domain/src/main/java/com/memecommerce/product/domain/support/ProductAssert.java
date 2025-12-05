package com.memecommerce.product.domain.support;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.List;

public class ProductAssert {
  private ProductAssert() {}

  // 일반적인 검증(필수 여부 말고 범위/상태 등)
  public static void require(boolean cond, String msg) {
    if (!cond) {
      throw new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, msg);
    }
  }

  // "필수 입력값" 전용 헬퍼
  public static void requireRequired(boolean cond, String fieldName) {
    if (!cond) {
      String msg = "%s는(은) 필수 입력값입니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, msg);
    }
  }

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      String msg = "%s는(은) 필수 입력값입니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, msg);
    }
    return value;
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    if (value == null) {
      String msg = "%s는(은) 필수 입력값입니다.".formatted(fieldName);
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, msg);
    }
    return value;
  }

  // 기존 유틸들은 그대로 두기
  public static boolean nonBlank(String s) {
    return s != null && !s.isBlank();
  }

  public static boolean isEmpty(List<?> xs) {
    return xs == null || xs.isEmpty();
  }

  public static <T> T coalesce(T a, T b) { return a != null ? a : b; }
}