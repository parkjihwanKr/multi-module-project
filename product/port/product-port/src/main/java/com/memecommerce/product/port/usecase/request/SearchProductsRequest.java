package com.memecommerce.product.port.usecase.request;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchProductsRequest {

  private final String title;
  private final ProductCategory category;
  private final List<ProductTag> tags;
  private final BigDecimal minPrice;
  private final BigDecimal maxPrice;
  private final String sort;
  private final Integer limit;
  private final String nextToken;

  @Builder
  public SearchProductsRequest(
      String title, String category, List<String> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    this.title = trimToNull(title);
    this.category = ProductCategory.from(category);
    this.tags = ProductTag.listOf(tags);
    this.minPrice = minPrice;
    this.maxPrice = maxPrice;
    this.sort = sort;
    this.limit = limit;
    this.nextToken = nextToken;
  }

  public static SearchProductsRequest of(
      String title, String category, List<String> tags,
      BigDecimal minPrice, BigDecimal maxPrice, String sort,
      Integer limit, String nextToken) {
    return SearchProductsRequest.builder()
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
