package com.memecommerce.platform.adapters.core.http;

import java.util.Map;

public final class HttpHeaders {
  private HttpHeaders() {}

  /**
   * API Gateway는 헤더 키가 소문자/원본 혼재될 수 있어 방어적으로 읽는다.
   * ex) "Idempotency-Key" / "idempotency-key"
   */
  public static String readIgnoreCase(Map<String, String> headers, String key) {
    if (headers == null || headers.isEmpty()) return null;

    // 1) 그대로
    String v = headers.get(key);
    if (v != null) return v;

    // 2) 소문자
    v = headers.get(key.toLowerCase());
    if (v != null) return v;

    // 3) 전체 스캔(완전 방어)
    for (Map.Entry<String, String> e : headers.entrySet()) {
      if (e.getKey() != null && e.getKey().equalsIgnoreCase(key)) {
        return e.getValue();
      }
    }
    return null;
  }
}