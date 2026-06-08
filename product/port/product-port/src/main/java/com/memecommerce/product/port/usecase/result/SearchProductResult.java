package com.memecommerce.product.port.usecase.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchProductResult {

  private final String id;
  private final String title;
  private final String description;
  private final String category;
  private final List<String> tags;
  private final BigDecimal price;
  private final String coverImageKey;
  private final Long searchBoostScore;
  private final Long viewCount;
  private final Instant createdAt;

  @Builder
  public SearchProductResult(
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
    this.viewCount = viewCount;
    this.createdAt = createdAt;
  }

  public static SearchProductResult of(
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
    return SearchProductResult.builder()
        .id(id)
        .title(title)
        .description(description)
        .category(category)
        .tags(tags)
        .price(price)
        .coverImageKey(coverImageKey)
        .searchBoostScore(searchBoostScore)
        .viewCount(viewCount)
        .createdAt(createdAt)
        .build();
  }
}
