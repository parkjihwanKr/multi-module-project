package com.memecommerce.product.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.Arrays;
import java.util.Locale;

public enum ProductCategory {

  ALL("", "전체"),
  DIGITAL("DIGITAL", "디지털"),
  INTERIOR("INTERIOR", "리빙"),
  FOOD("FOOD", "푸드"),
  OFFICE("OFFICE", "오피스"),
  GOODS("GOODS", "굿즈"),
  LIFE("LIFE", "라이프"),
  FASHION("FASHION", "패션"),
  BEAUTY("BEAUTY", "뷰티"),
  ACCESSORY("ACCESSORY", "액세서리"),
  ELECTRONICS("ELECTRONICS", "전자기기"),
  KITCHEN("KITCHEN", "주방"),
  FURNITURE("FURNITURE", "가구"),
  PET("PET", "반려동물"),
  SPORTS("SPORTS", "스포츠"),
  HOBBY("HOBBY", "취미"),
  STATIONERY("STATIONERY", "문구"),
  BOOK("BOOK", "도서"),
  TOY("TOY", "완구"),
  BABY("BABY", "유아"),
  TRAVEL("TRAVEL", "여행"),
  HEALTH("HEALTH", "건강"),
  AUTOMOTIVE("AUTOMOTIVE", "자동차"),
  GIFT("GIFT", "선물"),
  CUSTOM("CUSTOM", "커스텀"),
  ETC("ETC", "기타");

  private final String code;
  private final String label;

  ProductCategory(String code, String label) {
    this.code = code;
    this.label = label;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  public String getLabel() {
    return label;
  }

  @JsonCreator
  public static ProductCategory from(String value) {
    if (value == null) return null;

    String normalized = value.trim();

    if (normalized.isEmpty()) return ALL;

    return Arrays.stream(values())
        .filter(category -> category.matches(normalized))
        .findFirst()
        .orElseThrow(()-> new ProductCustomException(
            ProductExceptionCode.INVALID_ARGUMENT, "알 수 없는 상품 카테고리입니다."));
  }

  private boolean matches(String value) {
    String normalized = value.trim();

    return code.equalsIgnoreCase(normalized)
        || label.equals(normalized)
        || name().equals(normalized.toUpperCase(Locale.ROOT));
  }
}