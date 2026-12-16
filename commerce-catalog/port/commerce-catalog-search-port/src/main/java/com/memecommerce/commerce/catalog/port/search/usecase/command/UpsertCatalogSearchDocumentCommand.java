package com.memecommerce.commerce.catalog.port.search.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;

public final class UpsertCatalogSearchDocumentCommand {

  private final String id;
  private final String title;
  private final String sourceType;
  private final String description;
  private final String price;
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final List<String> tags;
  private final String status;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String coverImageKey;
  private final String ownerNickname;
  private final String createdAt;
  private final String updatedAt;

  private UpsertCatalogSearchDocumentCommand(
      String id,
      String title,
      String sourceType,
      String description,
      String price,
      String category,
      List<String> color,
      List<String> size,
      List<String> tags,
      String status,
      boolean searchable,
      Long searchBoostScore,
      String coverImageKey,
      String ownerNickname,
      String createdAt,
      String updatedAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.title = ValidationAssert.requireNonBlank("title", title);
    this.sourceType = ValidationAssert.requireNonBlank("sourceType", sourceType);
    this.description = ValidationAssert.normalizeBlankToNull(description);
    this.price = ValidationAssert.requireNonBlank("price", price);
    this.category = ValidationAssert.requireNonBlank("category", category);
    this.color = (color == null ? List.of() : List.copyOf(color));
    this.size = (size == null ? List.of() : List.copyOf(size));
    this.tags = List.copyOf(ValidationAssert.normalizeList(tags));
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.searchable = searchable;
    this.searchBoostScore =
        ValidationAssert.requireNonNegative(
            "searchBoostScore", searchBoostScore == null ? 0L : searchBoostScore);
    this.coverImageKey = ValidationAssert.normalizeBlankToNull(coverImageKey);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.createdAt = ValidationAssert.requireNonBlank("createdAt", createdAt);
    this.updatedAt = ValidationAssert.requireNonBlank("updatedAt", updatedAt);
  }

  public static UpsertCatalogSearchDocumentCommand of(
      String id,
      String title,
      String sourceType,
      String description,
      String price,
      String category,
      List<String> color,
      List<String> size,
      List<String> tags,
      String status,
      boolean searchable,
      Long searchBoostScore,
      String coverImageKey,
      String ownerNickname,
      String createdAt,
      String updatedAt) {
    return new UpsertCatalogSearchDocumentCommand(
        id,
        title,
        sourceType,
        description,
        price,
        category,
        color,
        size,
        tags,
        status,
        searchable,
        searchBoostScore,
        coverImageKey,
        ownerNickname,
        createdAt,
        updatedAt);
  }

  public String getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getSourceType() {
    return sourceType;
  }

  public String getDescription() {
    return description;
  }

  public String getPrice() {
    return price;
  }

  public String getCategory() {
    return category;
  }

  public List<String> getColor() {
    return color;
  }

  public List<String> getSize() {
    return size;
  }

  public List<String> getTags() {
    return tags;
  }

  public String getStatus() {
    return status;
  }

  public boolean isSearchable() {
    return searchable;
  }

  public Long getSearchBoostScore() {
    return searchBoostScore;
  }

  public String getCoverImageKey() {
    return coverImageKey;
  }

  public String getOwnerNickname() {
    return ownerNickname;
  }

  public String getCreatedAt() {
    return createdAt;
  }

  public String getUpdatedAt() {
    return updatedAt;
  }
}
