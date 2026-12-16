package com.memecommerce.commerce.catalog.port.search.usecase.request;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogColor;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSize;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class SearchCatalogsRequest {
  private final String title;
  private final String sourceType;
  private final String category;
  private final List<CatalogTag> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final Integer limit;
  private final String nextToken;
  private final String status;
  private final List<String> colors;
  private final List<String> sizes;

  @Builder(toBuilder = true)
  public SearchCatalogsRequest(
      String title,
      String sourceType,
      String category,
      List<CatalogTag> tags,
      BigDecimal minPrice,
      BigDecimal maxPrice,
      String sort,
      Integer limit,
      String nextToken,
      String status,
      List<String> colors,
      List<String> sizes) {
    // HTTP 외의 호출자가 명령을 직접 만들 때도 길이와 지원 유형을 동일하게 검증한다.
    this.title = text(title);
    if (this.title.length() > 1000) throw new IllegalArgumentException("검색어는 1000자 이하여야 합니다.");
    String normalizedSourceType = text(sourceType).toUpperCase(Locale.ROOT);
    if (!normalizedSourceType.isEmpty()
        && !List.of("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM").contains(normalizedSourceType))
      throw new IllegalArgumentException("지원하지 않는 상품 유형입니다.");
    this.category = CommerceCatalogCategory.fromCode(category).getCode();
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    if (this.tags.size() > 10) throw new IllegalArgumentException("검색 태그는 최대 10개까지 입력할 수 있습니다.");
    // 가격 범위를 먼저 검증하고, 결과 정렬·페이지 크기·토큰 길이도 제한한다.
    this.minPrice = minPrice;
    this.maxPrice = maxPrice;
    if ((minPrice != null && minPrice.signum() < 0)
        || (maxPrice != null && maxPrice.signum() < 0)
        || (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0))
      throw new IllegalArgumentException("검색 가격 범위가 올바르지 않습니다.");
    this.sort = text(sort).isEmpty() ? "RELEVANCE" : text(sort).toUpperCase(Locale.ROOT);
    if (!this.sort.equals("RELEVANCE"))
      throw new IllegalArgumentException("벡터 상품 검색은 RELEVANCE 정렬만 지원합니다.");
    this.limit = limit == null ? 20 : limit;
    if (this.limit < 1 || this.limit > 50)
      throw new IllegalArgumentException("limit은 1 이상 50 이하여야 합니다.");
    this.nextToken = text(nextToken);
    if (this.nextToken.length() > 8192) throw new IllegalArgumentException("검색 페이지 토큰이 너무 깁니다.");
    this.status = text(status).toUpperCase(Locale.ROOT);
    if (!this.status.isEmpty() && !List.of("ON_SALE", "COMING_SOON").contains(this.status))
      throw new IllegalArgumentException("검색 상태는 ON_SALE 또는 COMING_SOON이어야 합니다.");
    // 색상·사이즈는 상품 옵션이다. 유형이 생략되면 PRODUCT로 제한하고 다른 유형과의 조합은 거부한다.
    this.colors = codes(colors, true);
    this.sizes = codes(sizes, false);
    boolean hasProductOptions = !this.colors.isEmpty() || !this.sizes.isEmpty();
    if (hasProductOptions && !normalizedSourceType.isEmpty() && !"PRODUCT".equals(normalizedSourceType))
      throw new IllegalArgumentException("색상과 사이즈는 PRODUCT 검색에서만 사용할 수 있습니다.");
    this.sourceType = hasProductOptions && normalizedSourceType.isEmpty() ? "PRODUCT" : normalizedSourceType;
  }

  public static SearchCatalogsRequest of(
      String title,
      String sourceType,
      String category,
      List<CatalogTag> tags,
      BigDecimal minPrice,
      BigDecimal maxPrice,
      String sort,
      Integer limit,
      String nextToken) {
    return new SearchCatalogsRequest(
        title,
        sourceType,
        category,
        tags,
        minPrice,
        maxPrice,
        sort,
        limit,
        nextToken,
        "",
        List.of(),
        List.of());
  }

  private static List<String> codes(List<String> values, boolean color) {
    if (values == null) return List.of();
    if (values.size() > 10) throw new IllegalArgumentException("옵션 검색 조건은 최대 10개까지 입력할 수 있습니다.");
    return values.stream()
        .map(
            value -> {
              if (value == null || value.isBlank())
                throw new IllegalArgumentException("옵션 검색 조건은 비어 있을 수 없습니다.");
              return color
                  ? CommerceCatalogColor.fromCode(value).getCode()
                  : CommerceCatalogSize.fromCode(value).getCode();
            })
        .distinct()
        .toList();
  }

  private static String text(String value) {
    return value == null ? "" : value.trim();
  }
}
