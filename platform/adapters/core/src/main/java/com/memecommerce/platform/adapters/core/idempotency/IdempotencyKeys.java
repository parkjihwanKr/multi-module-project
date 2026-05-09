package com.memecommerce.platform.adapters.core.idempotency;

public class IdempotencyKeys {

  private IdempotencyKeys(){}

  public static String addPrefix(String idemKey, String prefix) {
    if (prefix == null || prefix.isBlank()) {
      throw new IllegalArgumentException("prefix는 필수입니다.");
    }
    String p = prefix.trim();

    // prefix는 간단히 영문/숫자/_ 만 허용(정책은 너가 조절)
    if (!p.matches("^[A-Z0-9_]+$")) {
      throw new IllegalArgumentException("prefix 형식이 올바르지 않습니다.(A-Z0-9_)");
    }

    // 클라가 이미 prefix를 보냈다면 규칙 위반으로 처리(단일 규칙 유지)
    // - 이미 '#' 또는 ':' 구분자가 있는지 검사
    if (IdempotencyKeyValidator.parsePrefixOrNull(idemKey) != null) {
      throw new IllegalArgumentException(IdempotencyKeyValidator.HEADER + "는 prefix 없이 UUID만 보내야 합니다.");
    }

    return getIdemKey(p, idemKey);
  }

  private static String getIdemKey(String p, String idemKey){
    return p + "#" + idemKey;
  }
}
