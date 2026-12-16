package com.memecommerce.platform.idempotency;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;

public class IdempotencyKeys {

  private IdempotencyKeys(){}

  public static String addPrefix(String idemKey, String prefix) {
    if (prefix == null || prefix.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "prefix는 필수입니다.");
    }
    String p = prefix.trim();

    // Keep the prefix simple and predictable.
    if (!p.matches("^[A-Z0-9_]+$")) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "prefix에는 영문 대문자, 숫자, _만 사용할 수 있습니다.");
    }

    // Reject keys that already include a prefix delimiter.
    if (IdempotencyKeyValidator.parsePrefixOrNull(idemKey) != null) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR,
          IdempotencyKeyValidator.HEADER + "는 기존 접두어 없이 전달해야 합니다.");
    }

    return getIdemKey(p, idemKey);
  }

  private static String getIdemKey(String p, String idemKey){
    return p + "#" + idemKey;
  }
}