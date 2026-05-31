package com.memecommerce.product.infra.search;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;

public final class ProductSearchPageSupport {

  private ProductSearchPageSupport() {
  }

  public static final int DEFAULT_PAGE = 0;
  public static final int DEFAULT_FROM = 0;
  public static final int DEFAULT_LIMIT = 20;

  public static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }

  public static String valueOrEmpty(String value) {
    return hasText(value) ? value : "";
  }

  public static int resolveLimit(Integer limit) {
    if (limit == null || limit <= 0) {
      return DEFAULT_LIMIT;
    }

    return limit;
  }

  public static int resolveAlgoliaPage(String nextToken) {
    if (!hasText(nextToken)) {
      return DEFAULT_PAGE;
    }

    return parsePositiveOrZero(
        nextToken,
        DEFAULT_PAGE,
        "nextToken은 숫자 형태의 page 값이어야 합니다.");
  }

  public static int resolveOpenSearchFrom(String nextToken) {
    if (!hasText(nextToken)) {
      return DEFAULT_FROM;
    }

    return parsePositiveOrZero(
        nextToken,
        DEFAULT_FROM,
        "nextToken은 숫자 offset 값이어야 합니다.");
  }

  private static int parsePositiveOrZero(String value, int minimum, String message) {
    try {
      return Math.max(minimum, Integer.parseInt(value));
    } catch (NumberFormatException e) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, message);
    }
  }
}