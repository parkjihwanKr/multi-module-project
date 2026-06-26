package com.memecommerce.platform.lambda.http.contract.request;

import java.util.Map;

public final class HttpHeaders {
  private HttpHeaders() {}

  /**
   * Reads a header value without depending on the original header key casing.
   * ex) "Idempotency-Key" / "idempotency-key"
   */
  public static String readIgnoreCase(Map<String, String> headers, String key) {
    if (headers == null || headers.isEmpty()) return null;

    // 1) Exact key.
    String v = headers.get(key);
    if (v != null) return v;

    // 2) Lower-case key.
    v = headers.get(key.toLowerCase());
    if (v != null) return v;

    // 3) Full scan as a fallback.
    for (Map.Entry<String, String> e : headers.entrySet()) {
      if (e.getKey() != null && e.getKey().equalsIgnoreCase(key)) {
        return e.getValue();
      }
    }
    return null;
  }
}