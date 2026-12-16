package com.memecommerce.commerce.catalog.port.export.usecase.snapshot;

import java.util.List;
import java.util.Objects;
import lombok.Getter;
@Getter
public final class ChatbotCatalogSnapshot {
  private final Long searchBoostScore;
  private final String catalogId;
  private final String sourceId;
  private final String sourceType;
  private final String title;
  private final String description;
  private final String price;
  private final String thumbnailImageKey;
  private final String category;
  private final String status;
  private final boolean searchable;
  private final List<String> tags;
  private final List<String> colors;
  private final List<String> sizes;
  public ChatbotCatalogSnapshot(String catalogId, String sourceId, String sourceType, String title, String description,
      String price, String thumbnailImageKey, String category, List<String> tags, List<String> colors, List<String> sizes) {
    this(catalogId, sourceId, sourceType, title, description, price, thumbnailImageKey,
        category, "ON_SALE", true, tags, colors, sizes);
  }

  public ChatbotCatalogSnapshot(String catalogId, String sourceId, String sourceType, String title, String description,
      String price, String thumbnailImageKey, String category, String status, boolean searchable,
      List<String> tags, List<String> colors, List<String> sizes) {
    this(catalogId, sourceId, sourceType, title, description, price, thumbnailImageKey, category, status, searchable, tags, colors, sizes, 0L);
  }

  public ChatbotCatalogSnapshot(String catalogId, String sourceId, String sourceType, String title, String description,
      String price, String thumbnailImageKey, String category, String status, boolean searchable,
      List<String> tags, List<String> colors, List<String> sizes, Long searchBoostScore) {
    this.searchBoostScore = searchBoostScore == null ? 0L : searchBoostScore;
    this.status = Objects.requireNonNull(status);
    this.searchable = searchable;
    this.catalogId = Objects.requireNonNull(catalogId);
    this.sourceId = Objects.requireNonNull(sourceId);
    this.sourceType = Objects.requireNonNull(sourceType);
    this.title = Objects.requireNonNull(title);
    this.description = description == null ? "" : description;
    this.price = Objects.requireNonNull(price);
    this.thumbnailImageKey = thumbnailImageKey == null ? "" : thumbnailImageKey;
    this.category = category == null ? "" : category;
    this.tags = List.copyOf(tags); this.colors = List.copyOf(colors); this.sizes = List.copyOf(sizes);
  }
}

