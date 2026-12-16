package com.memecommerce.promotion.domain.entity;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;

@Getter
public enum PromotionType {
  MAIN_BANNER("MAIN-BANNER"),
  CATEGORY_FEATURED("CATEGORY-FEATURED"),
  SEARCH_BOOST("SEARCH-BOOST"),
  TIME_SALE("TIME_SALE");

  private final String code;

  PromotionType(String code) {
    this.code = code;
  }

  public static PromotionType from(String code) {
    if (code == null || code.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_EXIST_TYPE);
    }
    String normalized = code.trim().toUpperCase(Locale.ROOT).replace("_", "-");
    Set<PromotionType> typeSet = Set.of(values());
    for (PromotionType type : typeSet) {
      if (type.code.replace("_", "-").equals(normalized)
          || type.name().replace("_", "-").equals(normalized)) return type;
    }
    throw new PromotionCustomException(PromotionExceptionCode.NOT_EXIST_TYPE);
  }
}
