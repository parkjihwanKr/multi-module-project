package com.memecommerce.commerce.catalog.api.parser;

import com.memecommerce.commerce.catalog.api.query.SearchCatalogQueryParams;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class CatalogSearchQueryParamParser {

  private static final String DEFAULT_SORT = "RELEVANCE";
  private static final int DEFAULT_LIMIT = 20;
  private static final int MAX_LIMIT = 50;

  private CatalogSearchQueryParamParser() {}

  public static SearchCatalogQueryParams parse(Map<String, String> queryParams) {
    Map<String, String> params = queryParams == null ? Map.of() : queryParams;

    String title = normalize(params.get("q"));
    String sourceType = parseSourceType(params.get("type"));
    String category = normalize(params.get("category"));
    List<String> tags = parseTags(params.get("tags"));
    BigDecimal minPrice = parseBigDecimal(params.get("minPrice"), "minPrice");
    BigDecimal maxPrice = parseBigDecimal(params.get("maxPrice"), "maxPrice");
    String sort = resolveSort(params.get("sort"));
    int limit = resolveLimit(params.get("limit"));
    String nextToken = normalize(params.get("nextToken"));

    validatePriceRange(minPrice, maxPrice);

    return SearchCatalogQueryParams.of(
        title, sourceType, category, tags, minPrice, maxPrice, sort, limit, nextToken);
  }

  private static String parseSourceType(String value) {
    String sourceType = normalize(value);
    if (sourceType == null) {
      return null;
    }

    return switch (sourceType.toUpperCase(java.util.Locale.ROOT)) {
      case "PRODUCT", "EMOJI", "MEME_EMOJI" -> sourceType.toUpperCase(java.util.Locale.ROOT);
      default -> throw new IllegalArgumentException(
          "type은 PRODUCT, EMOJI, MEME_EMOJI 중 하나여야 합니다.");
    };
  }

  private static List<String> parseTags(String value) {
    if (value == null || value.isBlank()) return List.of();

    return Arrays.stream(value.split(","))
        .map(String::trim)
        .filter(tag -> !tag.isBlank())
        .toList();
  }

  private static BigDecimal parseBigDecimal(String value, String fieldName) {
    if (value == null || value.isBlank()) return null;

    try {
      BigDecimal decimal = new BigDecimal(value.trim());

      if (decimal.compareTo(BigDecimal.ZERO) < 0)
        throw new IllegalArgumentException(fieldName + "는 0 이상이어야 합니다.");

      return decimal;
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(fieldName + "는 숫자 형식이어야 합니다.");
    }
  }

  private static void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
    if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
      throw new IllegalArgumentException("minPrice는 maxPrice보다 클 수 없습니다.");
    }
  }

  private static String resolveSort(String value) {
    String normalized = normalize(value);
    if (normalized == null) {
      return DEFAULT_SORT;
    }

    if (!isAllowedSort(normalized)) {
      throw new IllegalArgumentException(
          "sort는 RELEVANCE, LATEST, PRICE_ASC, PRICE_DESC 중 하나여야 합니다."
      );
    }

    return normalized;
  }

  private static int resolveLimit(String value) {
    if (value == null || value.isBlank()) {
      return DEFAULT_LIMIT;
    }

    try {
      int limit = Integer.parseInt(value.trim());

      if (limit < 1 || limit > MAX_LIMIT) {
        throw new IllegalArgumentException("limit은 1 이상 50 이하여야 합니다.");
      }

      return limit;
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("limit은 숫자 형식이어야 합니다.");
    }
  }

  private static boolean isAllowedSort(String sort) {
    return "RELEVANCE".equals(sort)
        || "LATEST".equals(sort)
        || "PRICE_ASC".equals(sort)
        || "PRICE_DESC".equals(sort);
  }

  private static String normalize(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }
}
