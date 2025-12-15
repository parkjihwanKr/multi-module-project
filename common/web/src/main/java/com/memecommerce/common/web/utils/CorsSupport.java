package com.memecommerce.common.web.utils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class CorsSupport {
  private CorsSupport() {}

  public static final String DEFAULT_ORIGIN =
      System.getenv().getOrDefault("CORS_DEFAULT_ORIGIN", "http://localhost:5173");

  public static final Set<String> ORIGIN_WHITELIST = new HashSet<>(
      Arrays.asList(System.getenv()
          .getOrDefault("CORS_ORIGIN_WHITELIST", DEFAULT_ORIGIN)
          .split("\\s*,\\s*"))
  );

  /** 브라우저 Origin 헤더에서 허용 Origin을 선택 (credentials=true라 * 금지) */
  public static String pickOrigin(Map<String,String> headers) {
    if (headers == null) return DEFAULT_ORIGIN;
    String origin = headers.getOrDefault("origin", headers.get("Origin"));
    return (origin != null && ORIGIN_WHITELIST.contains(origin)) ? origin : DEFAULT_ORIGIN;
  }

  /** CORS(+JSON) 기본 헤더 */
  public static Map<String,String> corsHeaders(String origin) {
    Map<String,String> h = new LinkedHashMap<>();
    h.put("Access-Control-Allow-Origin", origin);
    h.put("Access-Control-Allow-Credentials", "true");
    h.put("Access-Control-Allow-Headers", "authorization,content-type");
    h.put("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,DELETE,OPTIONS");
    h.put("Vary", "Origin");
    h.put("Content-Type", "application/json");
    return h;
  }
}
