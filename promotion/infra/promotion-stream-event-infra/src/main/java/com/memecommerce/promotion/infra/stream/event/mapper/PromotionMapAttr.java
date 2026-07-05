package com.memecommerce.promotion.infra.stream.event.mapper;

import java.util.Map;

public final class PromotionMapAttr {
  private PromotionMapAttr() {}

  public static String asString(Object v) {
    return v == null ? null : String.valueOf(v);
  }

  public static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }

  public static String s(Map<String, Object> m, String k) {
    if (m == null) return null;
    Object v = m.get(k);
    return v == null ? null : String.valueOf(v);
  }

  public static long lng(Map<String, Object> m, String k) {
    if (m == null) return 0L;
    Object v = m.get(k);
    if (v == null) return 0L;
    if (v instanceof Number n) return n.longValue();
    try {
      return Long.parseLong(String.valueOf(v));
    } catch (Exception e) {
      return 0L;
    }
  }

  public static boolean bool(Map<String, Object> m, String k) {
    if (m == null) return false;
    Object v = m.get(k);
    if (v instanceof Boolean b) return b;
    if (v == null) return false;
    return Boolean.parseBoolean(String.valueOf(v));
  }
}
