package com.memecommerce.platform.lambda.http.auth;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CookieUtils {
  private CookieUtils(){}

  public static String buildCookie(
      String name, String value, int maxAgeSec,
      String domain, boolean secure) {
    boolean hostOnly = name != null && name.startsWith("__Host-");
    if (hostOnly && !secure) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "__Host- 쿠키에는 Secure 설정이 필요합니다.");
    }

    StringBuilder sb = new StringBuilder();
    sb.append(name).append("=")
        .append(value == null ? "" : value).append("; Path=/");
    if (!hostOnly && domain != null && !domain.isBlank()) {
      sb.append("; Domain=").append(domain);
    }

    if (maxAgeSec >= 0) sb.append("; Max-Age=").append(maxAgeSec);
    sb.append("; HttpOnly");
    if (secure) sb.append("; Secure");
    // 크로스 도메인 리다이렉트·호출 고려
    sb.append("; SameSite=Lax");
    return sb.toString();
  }

  public static Map<String, String> parseCookies(List<String> cookies, String headerCookie) {
    Map<String, String> out = new HashMap<>();
    if (cookies != null) {
      for (String c : cookies) merge(out, c);
    }
    if (headerCookie != null) {
      for (String c : headerCookie.split(";")) merge(out, c);
    }
    return out;
  }

  public static Map<String, String> getCookies(List<String> cookies) {
    return parseCookies(cookies, null);
  }

  // 편의: 특정 쿠키 한 개만 바로 얻기
  public static String getCookie(List<String> cookies, String name) {
    if (name == null || name.isBlank()) return null;
    Map<String, String> map = getCookies(cookies);
    return map.get(name);
  }

  private static void merge(Map<String,String> out, String raw) {
    if (raw == null) return;
    for (String p : raw.split(";")) {
      String[] kv = p.trim().split("=", 2);
      if (kv.length == 2) out.put(kv[0].trim(), kv[1].trim());
    }
  }

  public static String urlEnc(String s) {
    return URLEncoder.encode(s, StandardCharsets.UTF_8);
  }

  public static String extractCookie(Map<String, String> headers, String cookieName) {

    String rawCookie = findIgnoreCase(headers, "cookie");
    if (rawCookie == null || rawCookie.isBlank()) return null;

    String[] pairs = rawCookie.split(";");
    for (String pair : pairs) {
      String[] parts = pair.split("=", 2);
      if (parts.length != 2) {
        continue;
      }

      String name = parts[0].trim();
      String value = parts[1].trim();

      if (cookieName.equals(name)) {
        return value.isBlank() ? null : value;
      }
    }
    return null;
  }
  private static String findIgnoreCase(Map<String, String> headers, String key) {
    if (headers == null || headers.isEmpty() || key == null) {
      return null;
    }

    for (Map.Entry<String, String> entry : headers.entrySet()) {
      if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
        return entry.getValue();
      }
    }
    return null;
  }
}
