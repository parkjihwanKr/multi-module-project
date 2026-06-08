package com.memecommerce.product.domain.entity;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.Arrays;
import lombok.Getter;

@Getter
public enum ProductSize {

  S("S", "스몰"),
  M("M", "미디움"),
  L("L", "라지"),
  XL("XL", "엑스라지"),
  XXL("XXL", "투엑스라지");

  private final String code;
  private final String label;

  ProductSize(String code, String label) {
    this.code = code;
    this.label = label;
  }

  public String getCode() {
    return code;
  }

  public String getLabel() {
    return label;
  }

  public static ProductSize from(String value) {
    if (value == null || value.isBlank())
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);

    String normalized = value.trim().toUpperCase();

    // 1) XLL 오타/별칭 허용
    if ("XLL".equals(normalized))
      return XXL;

    // 2) code/name 기준 변환
    return Arrays.stream(values())
        .filter(size -> size.name().equals(normalized) || size.code.equals(normalized))
        .findFirst()
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.UNSUPPORTED_PRODUCT_SIZE));
  }
}