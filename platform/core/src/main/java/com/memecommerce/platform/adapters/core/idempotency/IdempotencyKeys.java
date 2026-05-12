package com.memecommerce.platform.core.idempotency;

public class IdempotencyKeys {

  private IdempotencyKeys(){}

  public static String addPrefix(String idemKey, String prefix) {
    if (prefix == null || prefix.isBlank()) {
      throw new IllegalArgumentException("prefix???„ìˆ˜?…ë‹ˆ??");
    }
    String p = prefix.trim();

    // prefix??ê°„ë‹¨???ë¬¸/?«ì/_ ë§??ˆìš©(?•ì±…?€ ?ˆê? ì¡°ì ˆ)
    if (!p.matches("^[A-Z0-9_]+$")) {
      throw new IllegalArgumentException("prefix ?•ì‹???¬ë°”ë¥´ì? ?ŠìŠµ?ˆë‹¤.(A-Z0-9_)");
    }

    // ?´ë¼ê°€ ?´ë? prefixë¥?ë³´ëƒˆ?¤ë©´ ê·œì¹™ ?„ë°˜?¼ë¡œ ì²˜ë¦¬(?¨ì¼ ê·œì¹™ ? ì?)
    // - ?´ë? '#' ?ëŠ” ':' êµ¬ë¶„?ê? ?ˆëŠ”ì§€ ê²€??
    if (IdempotencyKeyValidator.parsePrefixOrNull(idemKey) != null) {
      throw new IllegalArgumentException(IdempotencyKeyValidator.HEADER + "??prefix ?†ì´ UUIDë§?ë³´ë‚´???©ë‹ˆ??");
    }

    return getIdemKey(p, idemKey);
  }

  private static String getIdemKey(String p, String idemKey){
    return p + "#" + idemKey;
  }
}
