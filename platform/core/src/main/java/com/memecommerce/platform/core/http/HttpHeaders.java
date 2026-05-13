package com.memecommerce.platform.core.http;

import java.util.Map;

public final class HttpHeaders {
  private HttpHeaders() {}

  /**
   * API Gateway???¤ë” ?¤ê? ?Œë¬¸???ë³¸ ?¼ì¬?????ˆì–´ ë°©ì–´?ìœ¼ë¡??½ëŠ”??
   * ex) "Idempotency-Key" / "idempotency-key"
   */
  public static String readIgnoreCase(Map<String, String> headers, String key) {
    if (headers == null || headers.isEmpty()) return null;

    // 1) ê·¸ë?ë¡?
    String v = headers.get(key);
    if (v != null) return v;

    // 2) ?Œë¬¸??
    v = headers.get(key.toLowerCase());
    if (v != null) return v;

    // 3) ?„ì²´ ?¤ìº”(?„ì „ ë°©ì–´)
    for (Map.Entry<String, String> e : headers.entrySet()) {
      if (e.getKey() != null && e.getKey().equalsIgnoreCase(key)) {
        return e.getValue();
      }
    }
    return null;
  }
}