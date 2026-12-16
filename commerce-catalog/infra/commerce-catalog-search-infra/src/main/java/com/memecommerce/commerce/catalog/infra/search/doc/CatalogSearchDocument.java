package com.memecommerce.commerce.catalog.infra.search.doc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CatalogSearchDocument {

  private final String id;
  private final String title;
  private final String sourceType;
  private final String description;

  private final BigDecimal price;
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final List<String> tags;

  private final String status;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final Long viewCount;

  private final String coverImageKey;
  private final String ownerNickname;

  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private CatalogSearchDocument(
      String id,
      String title,
      String sourceType,
      String description,
      BigDecimal price,
      String category,
      List<String> color,
      List<String> size,
      List<String> tags,
      String status,
      boolean searchable,
      Long searchBoostScore,
      Long viewCount,
      String coverImageKey,
      String ownerNickname,
      Instant createdAt,
      Instant updatedAt
  ) {
    this.id = id;
    this.title = title;
    this.sourceType = sourceType;
    this.description = description;
    this.price = price;
    this.category = category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.status = status;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.viewCount = viewCount;
    this.coverImageKey = coverImageKey;
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
