package com.memecommerce.file.domain.support;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import java.util.List;

public final class FileAssert {

  private FileAssert() {}

  public static void require(boolean cond, String msg) {
    if (!cond) {
      throw new FileCustomException(FileExceptionCode.INVALID_ARGUMENT, msg);
    }
  }

  public static <T> T requireNonNull(String fieldName, T value) {
    if (value == null) {
      throw new FileCustomException(FileExceptionCode.REQUIRED_FIELDS, fieldName);
      // → message: "fieldName는(은) 필수 입력값입니다."
    }
    return value;
  }

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new FileCustomException(FileExceptionCode.REQUIRED_FIELDS, fieldName);
    }
    return value;
  }

  // 필요 시 재사용 유틸
  public static boolean nonBlank(String s) {
    return s != null && !s.isBlank();
  }

  public static boolean isEmpty(List<?> xs) {
    return xs == null || xs.isEmpty();
  }

  public static <T> T coalesce(T a, T b) {
    return a != null ? a : b;
  }
}
