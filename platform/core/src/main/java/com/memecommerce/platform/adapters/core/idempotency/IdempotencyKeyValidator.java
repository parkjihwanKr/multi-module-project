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
   * idemKey ?•ì±…:
   * - ?„ìˆ˜
   * - ê¸¸ì´: 8~128
   * - ?ˆìš© ë¬¸ì: A-Za-z0-9 . _ : - #
   *
   * @return trim??? íš¨ idemKey
   * @throws IllegalArgumentException ? íš¨?˜ì? ?Šìœ¼ë©??ˆì™¸(?¸ë“¤?¬ì—??400?¼ë¡œ ë§¤í•‘)
   */
  public static String requireValid(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException(HEADER + " ?¤ë”???„ìˆ˜?…ë‹ˆ??");
    }
    String v = raw.trim();
    if (v.length() < MIN || v.length() > MAX) {
      throw new IllegalArgumentException(HEADER + "??ìµœì†Œ 8, ìµœë? 128?ê¹Œì§€ ê°€?¥í•©?ˆë‹¤.");
    }
    if (!PATTERN.matcher(v).matches()) {
      throw new IllegalArgumentException(
          HEADER + "???„ë˜??ë¬¸ìë§?ê°€?¥í•©?ˆë‹¤.(A-Za-z0-9 . _ : - #)");
    }
    return v;
  }

  /**
   * prefix ?Œì‹±: "REFUND#xxx", "CHECK_OUT:xxx" ?±ì„ ì§€??
   * - '#' ?ëŠ” ':' ì¤?ë¨¼ì? ?˜ì˜¤??êµ¬ë¶„?ë? ?¬ìš©
   * - prefixê°€ ?†ìœ¼ë©?null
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
   * ?ˆìš© prefix ê°•ì œ (ex: Refund ?¸ë“¤?¬ëŠ” REFUNDë§??ˆìš©)
   * allowedPrefixesê°€ ë¹„ì–´?ˆìœ¼ë©?ê²€ì¦??ëµ.
   */
  public static void requireAllowedPrefix(String idemKey, Set<String> allowedPrefixes) {
    if (allowedPrefixes == null || allowedPrefixes.isEmpty()) return;

    String prefix = parsePrefixOrNull(idemKey);
    if (prefix == null || !allowedPrefixes.contains(prefix)) {
      throw new IllegalArgumentException(
          HEADER + " prefixê°€ ?¬ë°”ë¥´ì? ?ŠìŠµ?ˆë‹¤. allowed=" + allowedPrefixes);
    }
  }
}