package com.memecommerce.commerce.catalog.port.search.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchCatalogsCommand {

  private final String title;
  private final String sourceType;
  private final String category;
  private final List<CatalogTag> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final Integer limit;
  private final String nextToken;

  @Builder
  public SearchCatalogsCommand(
      String title, String sourceType, String category, List<CatalogTag> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    this.title = trimToNull(title);
    this.sourceType = trimToNull(sourceType);
    this.category = category;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.minPrice = minPrice;
    this.maxPrice = maxPrice;
    this.sort = sort;
    this.limit = limit;
    this.nextToken = nextToken;
  }

  public static SearchCatalogsCommand of(
      String title, String sourceType, String category, List<CatalogTag> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    return SearchCatalogsCommand.builder()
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

  private static String trimToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
