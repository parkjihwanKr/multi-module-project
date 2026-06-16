package com.memecommerce.commerce.catalog.port.usecase.response;

import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchCatalogsResponse {

  private final String id;
  private final String title;
  private final String description;
  private final String category;
  private final String color;
  private final String size;
  private final List<String> tags;
  private final String price;
  private final String coverImageKey;
  private final Long searchBoostScore;
  private final String createdAt;

  @Builder
  public SearchCatalogsResponse(
      String id,
      String title,
      String description,
      String category,
      String color,
      String size,
      List<String> tags,
      BigDecimal price,
      String coverImageKey,
      Long searchBoostScore,
      Instant createdAt) {
    this.id = id;
    this.title = title;
    this.description = description;
    this.category = category;
    this.color = color;
    this.size = size;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.price = CommerceCatalogResponseSupport.decimal(price);
    this.coverImageKey = coverImageKey;
    this.searchBoostScore = searchBoostScore;
    this.createdAt = CommerceCatalogResponseSupport.isoInstant(createdAt);
  }

  public static SearchCatalogsResponse from(SearchCatalogResult result) {
    if (result == null) return null;

    return SearchCatalogsResponse.builder()
        .id(result.getId())
        .title(result.getTitle())
        .description(result.getDescription())
        .category(result.getCategory())
        .tags(result.getTags())
        .price(result.getPrice())
        .coverImageKey(result.getCoverImageKey())
        .searchBoostScore(result.getSearchBoostScore())
        .createdAt(result.getCreatedAt())
        .build();
  }
}