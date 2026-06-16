package com.memecommerce.commerce.catalog.port.usecase.command;

import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchCatalogsCommand {

  private final String title;
  private final String category;
  private final List<CatalogTag> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final Integer limit;
  private final String nextToken;

  @Builder
  public SearchCatalogsCommand(
      String title, String category, List<CatalogTag> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    this.title = trimToNull(title);
    this.category = category;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.minPrice = minPrice;
    this.maxPrice = maxPrice;
    this.sort = sort;
    this.limit = limit;
    this.nextToken = nextToken;
  }

  public static SearchCatalogsCommand from(SearchCatalogsRequest request) {
    return SearchCatalogsCommand.builder()
        .title(request.getTitle())
        .category(request.getCategory())
        .tags(request.getTags())
        .minPrice(request.getMinPrice())
        .maxPrice(request.getMaxPrice())
        .sort(request.getSort())
        .limit(request.getLimit())
        .nextToken(request.getNextToken())
        .build();
  }

  private static String trimToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
