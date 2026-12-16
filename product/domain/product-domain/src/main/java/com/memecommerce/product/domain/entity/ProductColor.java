package com.memecommerce.product.domain.entity;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;

@Getter
public enum ProductColor {
  DEFAULT("DEFAULT", "색상 미사용"),
  BLACK("BLACK", "블랙"),
  WHITE("WHITE", "화이트"),
  GRAY("GRAY", "그레이"),
  BEIGE("BEIGE", "베이지"),
  BROWN("BROWN", "브라운"),
  NAVY("NAVY", "네이비"),
  BLUE("BLUE", "블루"),
  RED("RED", "레드"),
  PINK("PINK", "핑크"),
  GREEN("GREEN", "그린"),
  YELLOW("YELLOW", "옐로우"),
  ORANGE("ORANGE", "오렌지"),
  PURPLE("PURPLE", "퍼플");

  private final String code;
  private final String label;

  ProductColor(String code, String label) {
    this.code = code;
    this.label = label;
  }

  public String getCode() {
    return code;
  }

  public String getLabel() {
    return label;
  }

  public static List<ProductColor> fromCodes(List<String> values) {
    return values == null ? List.of() : values.stream().map(ProductColor::from).toList();
  }

  public static ProductColor from(String value) {
    if (value == null || value.isBlank())
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_PRODUCT_COLOR);

    String normalized = value.trim().toUpperCase();

    return Arrays.stream(values())
        .filter(color -> color.name().equals(normalized) || color.code.equals(normalized))
        .findFirst()
        .orElseThrow(
            () -> new ProductCustomException(ProductExceptionCode.UNSUPPORTED_PRODUCT_COLOR));
  }
}
