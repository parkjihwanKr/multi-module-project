package com.memecommerce.common.pagination;

import lombok.Builder;
import lombok.Value;

@Value
public class PageRequest<G> {
  int size;
  String cursor;  // BASE64

  @Builder
  private PageRequest(int size, String cursor) {
    this.size = size;
    this.cursor = trimToNull(cursor);
  }

  // 비정상/악의적 요청으로 인한 비용 폭탄 방지 -> 최대치 강제
  public int clampSize(int min, int max){
    int s = size <= 0 ? min : size;
    return Math.max(min, Math.min(s, max));
  }

  public int clampSizeMax100(int min){
    int s = size <= 0 ? min : size;
    return Math.max(min, Math.min(s, 100));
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

  public static String trimToNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  public static <G> PageRequest<G> of(int size, String cursor) {
    return PageRequest.<G>builder()
        .size(size)
        .cursor(cursor)
        .build();
  }
}
