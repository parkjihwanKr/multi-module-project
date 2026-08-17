package com.memecommerce.commerce.catalog.infra.search.doc;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;

public final class CatalogSearchPageSupport {

  public static final int DEFAULT_PAGE = 0;
  private static final int DEFAULT_LIMIT = 20;

  private CatalogSearchPageSupport() {
  }

  public static int resolveLimit(Integer limit) {
    if (limit == null || limit <= 0) {
      return DEFAULT_LIMIT;
    }
    return limit;
  }

  public static int resolveOffset(String nextToken) {
    if (!hasText(nextToken)) {
      return 0;
    }
    try {
      return Math.max(0, Integer.parseInt(nextToken));
    } catch (NumberFormatException e) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_FIELDS,
          "nextToken은 숫자 offset 값이어야 합니다.");
    }
  }

  public static int resolveOpenSearchFrom(String nextToken) {
    return resolveOffset(nextToken);
  }

  public static int resolvePage(String nextToken) {
    if (!hasText(nextToken)) {
      return 0;
    }
    try {
      return Math.max(0, Integer.parseInt(nextToken));
    } catch (NumberFormatException e) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_FIELDS,
          "nextToken은 숫자 page 값이어야 합니다.");
    }
  }

  public static int resolveAlgoliaPage(String nextToken) {
    return resolvePage(nextToken);
  }

  public static String valueOrEmpty(String value) {
    return hasText(value) ? value : "";
  }

  public static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
