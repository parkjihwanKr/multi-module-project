package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.port.usecase.result.SearchProductResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchProductsResponse {

  private final String id;
  private final String title;
  private final String description;
  private final String category;
  private final List<String> tags;
  private final BigDecimal price;
  private final String coverImageKey;
  private final Long searchBoostScore;
  private final long viewCount;
  private final Instant createdAt;

  @Builder
  public SearchProductsResponse(
      String id,
      String title,
      String description,
      String category,
      List<String> tags,
      BigDecimal price,
      String coverImageKey,
      Long searchBoostScore,
      Long viewCount,
      Instant createdAt) {
    this.id = id;
    this.title = title;
    this.description = description;
    this.category = category;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.price = price;
    this.coverImageKey = coverImageKey;
    this.searchBoostScore = searchBoostScore;
    this.viewCount = viewCount == null ? 0L : viewCount;
    this.createdAt = createdAt;
  }

  public static SearchProductsResponse from(SearchProductResult result) {
    if (result == null) {
      return null;
    }

    return SearchProductsResponse.builder()
        .id(result.getId())
        .title(result.getTitle())
        .description(result.getDescription())
        .category(result.getCategory())
        .tags(result.getTags())
        .price(result.getPrice())
        .coverImageKey(result.getCoverImageKey())
        .searchBoostScore(result.getSearchBoostScore())
        .viewCount(ProductResponseSupport.defaultViewCount(result.getViewCount()))
        .createdAt(result.getCreatedAt())
        .build();
  }
}
