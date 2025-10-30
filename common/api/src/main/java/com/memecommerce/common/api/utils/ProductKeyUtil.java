package com.memecommerce.common.api.utils;

import com.memecommerce.common.api.strategy.KeyStrategy;
import java.util.Locale;

public final class ProductKeyUtil {
  public static String slug(String s) {
    if (s == null) return "unknown";
    // 단순 슬러그화 예시
    String t = s.trim().toLowerCase(Locale.ROOT)
        .replaceAll("\\s+", "-")
        .replaceAll("[^a-z0-9-_]", "");
    return t.isBlank() ? "unknown" : t.substring(0, Math.min(t.length(), 60));
  }

  public static String productKey(String nickname, String productName, String filename, String kind /* "images"|"certs" */) {
    String ext   = KeyStrategy.extOf(filename);
    String ym    = KeyStrategy.ymPath();           // "YYYY/MM"
    String slug  = slug(productName);
    String fname = KeyStrategy.randName(ext);
    return "users/%s/products/%s/%s/%s/%s".formatted(nickname, slug, ym, kind, fname);
  }
}
