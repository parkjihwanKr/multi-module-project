package com.memecommerce.commerce.catalog.port.search.usecase.response;

import com.memecommerce.commerce.catalog.port.search.usecase.result.SearchCatalogResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchCatalogsResponse {

  private final String id;
  private final String sourceType;
  private final String status;
  private final String title;
  private final String description;
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final List<String> tags;
  private final String price;
  private final String coverImageKey;
  private final Long searchBoostScore;
  private final String createdAt;

  @Builder
  public SearchCatalogsResponse(
      String id,
      String sourceType,
      String status,
      String title,
      String description,
      String category,
      List<String> color,
      List<String> size,
      List<String> tags,
      BigDecimal price,
      String coverImageKey,
      Long searchBoostScore,
      Instant createdAt) {
    this.id = id;
    this.sourceType = sourceType;
    this.status = status;
    this.title = title;
    this.description = description;
    this.category = category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.price = decimal(price);
    this.coverImageKey = coverImageKey;
    this.searchBoostScore = searchBoostScore;
    this.createdAt = isoInstant(createdAt);
  }

  public static SearchCatalogsResponse from(SearchCatalogResult result) {
    if (result == null) return null;

    return SearchCatalogsResponse.builder()
        .id(result.getId())
        .title(result.getTitle())
        .description(result.getDescription())
        .category(result.getCategory())
        .color(result.getColor())
        .size(result.getSize())
        .tags(result.getTags())
        .price(result.getPrice())
        .coverImageKey(result.getCoverImageKey())
        .searchBoostScore(result.getSearchBoostScore())
        .createdAt(result.getCreatedAt())
        .build();
  }

  private String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  private String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }
}
