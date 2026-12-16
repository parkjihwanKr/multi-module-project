package com.memecommerce.commerce.catalog.api.parser;

import com.memecommerce.commerce.catalog.api.query.SearchCatalogQueryParams;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CatalogSearchQueryParamParser {

  private static final String DEFAULT_SORT = "RELEVANCE";
  private static final int DEFAULT_LIMIT = 20;
  private static final int MAX_LIMIT = 50;

  private CatalogSearchQueryParamParser() {}

  /** 추천 전용 입력을 의미 검색 문장과 명시적 필터로 변환한다. 기존 q 요청도 유지한다. */
  public static SearchCatalogsRequest toRecommendationCommand(Map<String, String> queryParams) {
    Map<String, String> params = new HashMap<>(queryParams == null ? Map.of() : queryParams);
    String name = recommendationText(params.get("name"), "상품명", 100);
    String description = recommendationText(params.get("description"), "설명", 700);
    var parts = new ArrayList<String>();
    if (name != null) parts.add("상품명: " + name);
    if (description != null) parts.add("설명: " + description);
    String keyword = normalize(params.get("q"));
    if (keyword != null) parts.add(keyword);
    if (parts.isEmpty()) {
      String type = parseSourceType(params.get("type"));
      if (type != null) parts.add(switch (type) {
        case "EMOJI" -> "이모지";
        case "MEME_EMOJI" -> "밈모지";
        default -> "상품";
      });
      String category = normalize(params.get("category"));
      if (category != null) parts.add("카테고리: " + category);
      parseTags(params.get("tags")).stream().map(CatalogTag::fromCode)
          .map(CatalogTag::getLabel).forEach(parts::add);
    }
    params.put("q", String.join("\n", parts));
    return toCommand(params);
  }

  private static String recommendationText(String value, String label, int maxLength) {
    String normalized = normalize(value);
    if (normalized != null && normalized.length() > maxLength)
      throw new IllegalArgumentException(label + "은 " + maxLength + "자 이하여야 합니다.");
    return normalized;
  }

  public static SearchCatalogsRequest toCommand(Map<String, String> queryParams) {
    // 제목 검색에는 q가 필요하다. 파싱된 필터와 페이지 조건을 검색 명령으로 전달한다.
    SearchCatalogQueryParams params = parse(queryParams);
    if (params.getTitle() == null || params.getTitle().isBlank()) {
      throw new IllegalArgumentException("상품 검색어를 입력해 주세요.");
    }
    return SearchCatalogsRequest.builder()
        .title(params.getTitle())
        .sourceType(params.getSourceType())
        .category(params.getCategory())
        .tags(params.getTags().stream().map(CatalogTag::fromCode).toList())
        .minPrice(params.getMinPrice())
        .maxPrice(params.getMaxPrice())
        .sort(params.getSort())
        .limit(params.getLimit())
        .nextToken(params.getNextToken())
        .status(params.getStatus())
        .colors(params.getColors())
        .sizes(params.getSizes())
        .build();
  }

  public static SearchCatalogQueryParams parse(Map<String, String> queryParams) {
    Map<String, String> params = queryParams == null ? Map.of() : queryParams;

    // HTTP 문자열의 공백을 정리하고 유형·가격·목록 필터를 각각 해석한다.
    String title = normalize(params.get("q"));
    String sourceType = parseSourceType(params.get("type"));
    String category = normalize(params.get("category"));
    List<String> tags = parseTags(params.get("tags"));
    BigDecimal minPrice = parseBigDecimal(params.get("minPrice"), "minPrice");
    BigDecimal maxPrice = parseBigDecimal(params.get("maxPrice"), "maxPrice");
    String sort = resolveSort(params.get("sort"));
    int limit = resolveLimit(params.get("limit"));
    // 이전 응답의 nextCursor 값을 요청에서는 nextToken으로 받아 전달한다.
    String nextToken = normalize(params.get("nextToken"));

    validatePriceRange(minPrice, maxPrice);

    return SearchCatalogQueryParams.builder()
        .title(title)
        .sourceType(sourceType)
        .category(category)
        .tags(tags)
        .minPrice(minPrice)
        .maxPrice(maxPrice)
        .sort(sort)
        .limit(limit)
        .nextToken(nextToken)
        .status(normalize(params.get("status")))
        .colors(parseTags(params.get("colors")))
        .sizes(parseTags(params.get("sizes")))
        .build();
  }

  private static String parseSourceType(String value) {
    String sourceType = normalize(value);
    if (sourceType == null) return null;

    return switch (sourceType.toUpperCase(java.util.Locale.ROOT)) {
      case "PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM" ->
          sourceType.toUpperCase(java.util.Locale.ROOT);
      default ->
          throw new IllegalArgumentException(
              "type은 PRODUCT, EMOJI, MEME_EMOJI, EMOJI_ITEM 중 하나여야 합니다.");
    };
  }

  // 태그뿐 아니라 색상·사이즈도 쉼표로 구분한 값을 사용한다.
  private static List<String> parseTags(String value) {
    if (value == null || value.isBlank()) return List.of();

    return Arrays.stream(value.split(",")).map(String::trim).filter(tag -> !tag.isBlank()).toList();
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
    if (normalized == null) return DEFAULT_SORT;

    if (!isAllowedSort(normalized))
      throw new IllegalArgumentException("벡터 상품 검색은 RELEVANCE 정렬만 지원합니다.");

    return normalized;
  }

  // 공개 API의 페이지 크기는 생략 시 20이고, 명시하면 1~50만 허용한다.
  private static int resolveLimit(String value) {
    if (value == null || value.isBlank()) return DEFAULT_LIMIT;

    try {
      int limit = Integer.parseInt(value.trim());

      if (limit < 1 || limit > MAX_LIMIT)
        throw new IllegalArgumentException("limit은 1 이상 50 이하여야 합니다.");

      return limit;
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("limit은 숫자 형식이어야 합니다.");
    }
  }

  private static boolean isAllowedSort(String sort) {
    return "RELEVANCE".equals(sort);
  }

  private static String normalize(String value) {
    if (value == null || value.isBlank()) return null;

    return value.trim();
  }
}
