package com.memecommerce.common.pagination;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PageRequest {
  int size;
  String cursor;  // BASE64

  public int clampSize(int min, int max){
    int s = size <= 0 ? min : size;
    return Math.max(min, Math.min(s, max));
  }

  public static int parseIntOrClamp(String s, int fallback, int min, int max) {
    int v = parseIntOr(s, fallback);
    return Math.max(min, Math.min(max, v));
  }

  public static int parseIntOr(String s, int fallback) {
    if (s == null || s.isBlank()) return fallback;
    try {
      return Integer.parseInt(s.trim());
    } catch (NumberFormatException ignored) {
      return fallback;
    }
  }
}
