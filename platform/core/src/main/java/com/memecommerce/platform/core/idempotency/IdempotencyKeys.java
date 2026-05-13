package com.memecommerce.platform.core.idempotency;

public class IdempotencyKeys {

  private IdempotencyKeys(){}

  public static String addPrefix(String idemKey, String prefix) {
    if (prefix == null || prefix.isBlank()) {
      throw new IllegalArgumentException("prefix is required");
    }
    String p = prefix.trim();

    // Keep the prefix simple and predictable.
    if (!p.matches("^[A-Z0-9_]+$")) {
      throw new IllegalArgumentException("prefix must match A-Z, 0-9, or _");
    }

    // Reject keys that already include a prefix delimiter.
    if (IdempotencyKeyValidator.parsePrefixOrNull(idemKey) != null) {
      throw new IllegalArgumentException(
          IdempotencyKeyValidator.HEADER + " must be sent without an existing prefix");
    }

    return getIdemKey(p, idemKey);
  }

  private static String getIdemKey(String p, String idemKey){
    return p + "#" + idemKey;
  }
}