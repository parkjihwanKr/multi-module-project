package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchProductsCommand {

  private final String title;
  private final ProductCategory category;
  private final List<CatalogTag> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final Integer limit;
  private final String nextToken;

  @Builder
  public SearchProductsCommand(
      String title, ProductCategory category, List<CatalogTag> tags,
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

  public static SearchProductsCommand from(SearchProductsRequest request) {
    return SearchProductsCommand.builder()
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
