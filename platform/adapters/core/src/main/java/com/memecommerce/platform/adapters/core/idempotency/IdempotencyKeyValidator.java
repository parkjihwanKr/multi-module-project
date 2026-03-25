package com.memecommerce.platform.adapters.core.idempotency;

import java.util.Set;
import java.util.regex.Pattern;

public final class IdempotencyKeyValidator {
  private IdempotencyKeyValidator() {}

  public static final String HEADER = "Idempotency-Key";

  private static final int MIN = 8;
  private static final int MAX = 128;
  private static final Pattern PATTERN = Pattern.compile("^[A-Za-z0-9._:-]+$");

  /**
   * idemKey 정책:
   * - 필수
   * - 길이: 8~128
   * - 허용 문자: A-Za-z0-9 . _ : - #
   *
   * @return trim된 유효 idemKey
   * @throws IllegalArgumentException 유효하지 않으면 예외(핸들러에서 400으로 매핑)
   */
  public static String requireValid(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException(HEADER + " 헤더는 필수입니다.");
    }
    String v = raw.trim();
    if (v.length() < MIN || v.length() > MAX) {
      throw new IllegalArgumentException(HEADER + "는 최소 8, 최대 128자까지 가능합니다.");
    }
    if (!PATTERN.matcher(v).matches()) {
      throw new IllegalArgumentException(
          HEADER + "는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : - #)");
    }
    return v;
  }

  /**
   * prefix 파싱: "REFUND#xxx", "CHECK_OUT:xxx" 등을 지원
   * - '#' 또는 ':' 중 먼저 나오는 구분자를 사용
   * - prefix가 없으면 null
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
   * 허용 prefix 강제 (ex: Refund 핸들러는 REFUND만 허용)
   * allowedPrefixes가 비어있으면 검증 생략.
   */
  public static void requireAllowedPrefix(String idemKey, Set<String> allowedPrefixes) {
    if (allowedPrefixes == null || allowedPrefixes.isEmpty()) return;

    String prefix = parsePrefixOrNull(idemKey);
    if (prefix == null || !allowedPrefixes.contains(prefix)) {
      throw new IllegalArgumentException(
          HEADER + " prefix가 올바르지 않습니다. allowed=" + allowedPrefixes);
    }
  }
}