package com.memecommerce.platform.core.idempotency;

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
   * @throws IllegalArgumentException when the key is invalid
   */
  public static String requireValid(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException(HEADER + " header is required");
    }
    String v = raw.trim();
    if (v.length() < MIN || v.length() > MAX) {
      throw new IllegalArgumentException(HEADER + " length must be between 8 and 128");
    }
    if (!PATTERN.matcher(v).matches()) {
      throw new IllegalArgumentException(
          HEADER + " only allows A-Za-z0-9 . _ : - #");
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
      throw new IllegalArgumentException(
          HEADER + " must be sent without a process prefix");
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
      throw new IllegalArgumentException(
          HEADER + " prefix is not allowed. allowed=" + allowedPrefixes);
    }
  }
}
