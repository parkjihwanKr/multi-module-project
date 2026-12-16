package com.memecommerce.common.types;

import java.util.Locale;

/** 상품의 색상·사이즈 조합을 식별하는 재고 키. */
public final class ProductInventoryKey {
  private ProductInventoryKey() {}
  public static String option(String value) {
    if (value == null) return null;
    String code = value.trim().toUpperCase(Locale.ROOT);
    if (!code.matches("[A-Z][A-Z0-9_]*")) throw new IllegalArgumentException("상품 옵션 코드가 올바르지 않습니다.");
    return code;
  }
  public static String sizeOption(String value) {
    return value == null ? null : ProductSizeCode.normalize(value);
  }
  public static String of(String productId, String color, String size) {
    if (productId == null || productId.isBlank()) throw new IllegalArgumentException("상품 ID는 필수입니다.");
    if (color == null && size == null) return productId;
    if (color == null || size == null || productId.contains("#"))
      throw new IllegalArgumentException("상품 색상과 사이즈를 함께 지정해야 합니다.");
    return productId + "#" + option(color) + "#" + sizeOption(size);
  }
}
