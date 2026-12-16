package com.memecommerce.commerce.catalog.api.query;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class SearchCatalogQueryParams {

  private final String title;
  private final String sourceType;
  private final String category;
  private final List<String> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final int limit;
  private final String nextToken;
  private final String status;
  private final List<String> colors;
  private final List<String> sizes;

  @Builder
  private SearchCatalogQueryParams(
      String title,
      String sourceType,
      String category,
      List<String> tags,
      BigDecimal minPrice,
      BigDecimal maxPrice,
      String sort,
      int limit,
      String nextToken,
      String status,
      List<String> colors,
      List<String> sizes) {
    this.title = title;
    this.sourceType = sourceType;
    this.category = category;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.minPrice = minPrice;
    this.maxPrice = maxPrice;
    this.sort = sort;
    this.limit = limit;
    this.nextToken = nextToken;
    this.status = status;
    this.colors = colors == null ? List.of() : List.copyOf(colors);
    this.sizes = sizes == null ? List.of() : List.copyOf(sizes);
  }

  public static SearchCatalogQueryParams of(
      String title,
      String sourceType,
      String category,
      List<String> tags,
      BigDecimal minPrice,
      BigDecimal maxPrice,
      String sort,
      int limit,
      String nextToken) {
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
        .build();
  }
}
