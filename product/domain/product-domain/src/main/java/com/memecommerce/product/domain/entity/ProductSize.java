package com.memecommerce.product.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.common.types.ProductSizeCode;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.List;
import java.util.Objects;

/** 고정 사이즈와 인치·호수·실측 규격을 동일한 코드로 표현하는 불변 값 객체. */
public final class ProductSize {
  public static final ProductSize XS = new ProductSize("XS", "엑스스몰");
  public static final ProductSize S = new ProductSize("S", "스몰");
  public static final ProductSize M = new ProductSize("M", "미디움");
  public static final ProductSize L = new ProductSize("L", "라지");
  public static final ProductSize XL = new ProductSize("XL", "엑스라지");
  public static final ProductSize XXL = new ProductSize("XXL", "투엑스라지");
  public static final ProductSize SHOE_230 = new ProductSize("230", "230mm");
  public static final ProductSize SHOE_235 = new ProductSize("235", "235mm");
  public static final ProductSize SHOE_240 = new ProductSize("240", "240mm");
  public static final ProductSize SHOE_245 = new ProductSize("245", "245mm");
  public static final ProductSize SHOE_250 = new ProductSize("250", "250mm");
  public static final ProductSize SHOE_255 = new ProductSize("255", "255mm");
  public static final ProductSize SHOE_260 = new ProductSize("260", "260mm");
  public static final ProductSize SHOE_265 = new ProductSize("265", "265mm");
  public static final ProductSize SHOE_270 = new ProductSize("270", "270mm");
  public static final ProductSize SHOE_275 = new ProductSize("275", "275mm");
  public static final ProductSize SHOE_280 = new ProductSize("280", "280mm");
  public static final ProductSize SHOE_285 = new ProductSize("285", "285mm");
  public static final ProductSize SHOE_290 = new ProductSize("290", "290mm");
  public static final ProductSize SHOE_295 = new ProductSize("295", "295mm");
  public static final ProductSize SHOE_300 = new ProductSize("300", "300mm");
  public static final ProductSize FREE = new ProductSize("FREE", "프리 사이즈");
  public static final ProductSize ONE_SIZE = new ProductSize("ONE_SIZE", "사이즈 미사용");
  public static final ProductSize A4 = new ProductSize("A4", "A4");
  public static final ProductSize A5 = new ProductSize("A5", "A5");
  public static final ProductSize B5 = new ProductSize("B5", "B5");
  private static final List<ProductSize> FIXED = List.of(XS, S, M, L, XL, XXL, SHOE_230, SHOE_235, SHOE_240, SHOE_245, SHOE_250, SHOE_255, SHOE_260, SHOE_265, SHOE_270, SHOE_275, SHOE_280, SHOE_285, SHOE_290, SHOE_295, SHOE_300, FREE, ONE_SIZE, A4, A5, B5);
  private final String code;
  private final String label;

  private ProductSize(String code, String label) { this.code = code; this.label = label; }
  @JsonValue public String getCode() { return code; }
  public String getLabel() { return label; }
  public static ProductSize[] values() { return FIXED.toArray(ProductSize[]::new); }
  public static List<ProductSize> fromCodes(List<String> values) {
    return values == null ? List.of() : values.stream().map(ProductSize::from).toList();
  }
  @JsonCreator
  public static ProductSize from(String value) {
    final String code;
    try { code = ProductSizeCode.normalize(value); }
    catch (IllegalArgumentException invalid) {
      throw new ProductCustomException(ProductExceptionCode.UNSUPPORTED_PRODUCT_SIZE);
    }
    return FIXED.stream().filter(size -> size.code.equals(code)).findFirst()
        .orElseGet(() -> new ProductSize(code, code));
  }
  @Override public boolean equals(Object other) {
    return other instanceof ProductSize size && code.equals(size.code);
  }
  @Override public int hashCode() { return Objects.hash(code); }
  @Override public String toString() { return code; }
}
