package com.memecommerce.common.types;

import java.util.Locale;
import java.util.Set;

/** 상품과 카탈로그가 공유하는 사이즈 코드 형식. 카테고리별 허용 여부는 상품 정책이 판단한다. */
public final class ProductSizeCode {
  private static final Set<String> FIXED = Set.of(
      "XS", "S", "M", "L", "XL", "XXL", "FREE", "ONE_SIZE", "A4", "A5", "B5");

  private ProductSizeCode() {}

  public static String normalize(String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException("사이즈는 필수입니다.");
    String code = value.trim().toUpperCase(Locale.ROOT);
    if ("XLL".equals(code)) code = "XXL";
    if (code.startsWith("SHOE_")) code = code.substring(5);
    if (FIXED.contains(code)
        || code.matches("(?:23[05]|24[05]|25[05]|26[05]|27[05]|28[05]|29[05]|300)")
        || code.matches("WAIST_(?:2[4-9]|3[0-9]|40)_IN")
        || code.matches("RING_(?:[1-9]|[12][0-9]|30)")
        || code.matches("LENGTH_[1-9][0-9]{0,2}_CM")
        || code.matches("DIMENSIONS_[1-9][0-9]{0,3}X[1-9][0-9]{0,3}(?:X[1-9][0-9]{0,3})?_MM")) {
      return code;
    }
    throw new IllegalArgumentException("지원하지 않는 상품 사이즈입니다: " + value);
  }
}
