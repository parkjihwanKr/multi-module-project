package com.memecommerce.common.api.utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class NormalizerUtils {
  private NormalizerUtils() {}

  public static String normalizeOptional(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  public static List<String> normalizeKeys(List<String> in) {
    if (in == null) return List.of();
    LinkedHashSet<String> set = new LinkedHashSet<>();
    for (String k : in) {
      if (k == null) continue;
      String t = k.trim();
      if (!t.isEmpty()) set.add(t);
    }
    return new ArrayList<>(set);
  }

  public static List<String> clamp(List<String> xs, int min, int max) {
    if (xs.size() <= max) return xs;
    return new ArrayList<>(xs.subList(0, max));
  }
}