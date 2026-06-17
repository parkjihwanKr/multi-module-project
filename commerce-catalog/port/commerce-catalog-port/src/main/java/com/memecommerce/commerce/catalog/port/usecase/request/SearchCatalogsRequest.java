package com.memecommerce.commerce.catalog.port.usecase.request;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchCatalogsRequest {

  private final String title;
  private final String category;
  private final List<CatalogTag> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final Integer limit;
  private final String nextToken;

  @Builder
  public SearchCatalogsRequest(
      String title, String category, List<String> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    this.title = trimToNull(title);
    this.category = category;
    this.tags = CatalogTag.listOf(tags);
    this.minPrice = minPrice;
    this.maxPrice = maxPrice;
    this.sort = sort;
    this.limit = limit;
    this.nextToken = nextToken;
  }

  public static SearchCatalogsRequest of(
      String title, String category, List<String> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    return SearchCatalogsRequest.builder()
        .title(title)
        .category(category)
        .tags(tags)
        .minPrice(minPrice)
        .maxPrice(maxPrice)
        .sort(sort)
        .limit(limit)
        .nextToken(nextToken)
        .build();
  }

  private static String trimToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
