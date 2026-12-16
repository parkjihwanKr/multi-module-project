package com.memecommerce.platform.idempotency;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.util.Set;
import java.util.regex.Pattern;

public final class IdempotencyKeyValidator {
  private IdempotencyKeyValidator() {}

  public static final String HEADER = "Idempotency-Key";

  private static final int MIN = 8;
  private static final int MAX = 128;
  private static final Pattern PATTERN = Pattern.compile("^[A-Za-z0-9._:-]+$");

  /**
   * Idempotency-Key policy:
   * - required
   * - length: 8-128
   * - allowed characters: A-Za-z0-9 . _ : -
   *
   * @return trimmed valid idempotency key
   * @throws GlobalCustomException 멱등성 키가 올바르지 않은 경우
   */
  public static String requireValid(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, HEADER + " 헤더는 필수입니다.");
    }
    String v = raw.trim();
    if (v.length() < MIN || v.length() > MAX) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, HEADER + "는 8~128자여야 합니다.");
    }
    if (!PATTERN.matcher(v).matches()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR,
          HEADER + "에는 영문, 숫자, ., _, :, -만 사용할 수 있습니다.");
    }
    return v;
  }

  /**
   * Validates a client-provided raw idempotency key.
   * Domain process prefixes such as PREPARE# are added by the server.
   */
  public static String requireValidRaw(String raw) {
    String v = requireValid(raw);
    if (parsePrefixOrNull(v) != null) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR,
          HEADER + "는 작업 접두어 없이 전달해야 합니다.");
    }
    return v;
  }

  /**
   * Parses a prefix such as "REFUND#xxx" or "CHECK_OUT:xxx".
   * Uses the first delimiter among '#' and ':'.
   * Returns null when no prefix exists.
   */
  public static String parsePrefixOrNull(String idemKey) {
    if (idemKey == null) return null;

    int hash = idemKey.indexOf('#');
    int colon = idemKey.indexOf(':');

    int idx;
    if (hash < 0) idx = colon;
    else if (colon < 0) idx = hash;
    else idx = Math.min(hash, colon);

    if (idx <= 0) return null;
    return idemKey.substring(0, idx);
  }

  /**
   * Enforces allowed prefixes when the caller provides a non-empty allow-list.
   */
  public static void requireAllowedPrefix(String idemKey, Set<String> allowedPrefixes) {
    if (allowedPrefixes == null || allowedPrefixes.isEmpty()) return;

    String prefix = parsePrefixOrNull(idemKey);
    if (prefix == null || !allowedPrefixes.contains(prefix)) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR,
          HEADER + "의 접두어가 허용되지 않습니다. 허용 접두어=" + allowedPrefixes);
    }
  }
}
