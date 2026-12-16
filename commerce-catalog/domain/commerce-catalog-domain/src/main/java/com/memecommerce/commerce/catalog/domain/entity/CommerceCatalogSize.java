package com.memecommerce.commerce.catalog.domain.entity;

import com.memecommerce.common.types.ProductSizeCode;
import java.util.Objects;

/** 상품의 가변 규격 코드를 그대로 보존하는 카탈로그 값 객체. */
public final class CommerceCatalogSize {
  public static final CommerceCatalogSize S = new CommerceCatalogSize("S");
  public static final CommerceCatalogSize M = new CommerceCatalogSize("M");
  public static final CommerceCatalogSize L = new CommerceCatalogSize("L");
  public static final CommerceCatalogSize XL = new CommerceCatalogSize("XL");
  public static final CommerceCatalogSize XXL = new CommerceCatalogSize("XXL");
  private final String code;
  private CommerceCatalogSize(String code) { this.code = code; }
  public String getCode() { return code; }
  public static CommerceCatalogSize fromCode(String value) {
    if (value == null || value.isBlank()) return null;
    return new CommerceCatalogSize(ProductSizeCode.normalize(value));
  }
  @Override public boolean equals(Object other) {
    return other instanceof CommerceCatalogSize size && code.equals(size.code);
  }
  @Override public int hashCode() { return Objects.hash(code); }
  @Override public String toString() { return code; }
}
