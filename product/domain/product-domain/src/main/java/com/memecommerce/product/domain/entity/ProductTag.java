package com.memecommerce.product.domain.entity;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public enum ProductTag {
  DAILY("DAILY", "데일리"),
  HOODIE("HOODIE", "후드"),
  TOP("TOP", "상의"),
  BOTTOM("BOTTOM", "하의"),
  OUTER("OUTER", "아우터"),
  SHOES("SHOES", "신발"),
  BAG("BAG", "가방"),
  ACCESSORY("ACCESSORY", "액세서리"),
  DIGITAL("DIGITAL", "디지털"),
  INTERIOR("INTERIOR", "인테리어"),
  GIFT("GIFT", "선물"),
  LIMITED("LIMITED", "한정판"),
  POPULAR("POPULAR", "인기"),
  NEW("NEW", "신상품");

  private final String code;
  private final String label;

  ProductTag(String code, String label) {
    this.code = code;
    this.label = label;
  }

  public String getCode() {
    return code;
  }

  public String getLabel() {
    return label;
  }

  public static ProductTag fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.UNSUPPORTED_PRODUCT_TAG);
    }

    String normalizedCode = code.trim().toUpperCase();

    return Arrays.stream(values())
        .filter(tag -> tag.code.equals(normalizedCode))
        .findFirst()
        .orElseThrow(() -> new ProductCustomException(
            ProductExceptionCode.UNSUPPORTED_PRODUCT_TAG));
  }

  public static List<ProductTag> listOf(List<String> codes) {
    if (codes == null || codes.isEmpty()) {
      return List.of();
    }

    return codes.stream()
        .filter(Objects::nonNull)
        .map(String::trim)
        .filter(code -> !code.isBlank())
        .map(ProductTag::fromCode)
        .distinct()
        .toList();
  }
}