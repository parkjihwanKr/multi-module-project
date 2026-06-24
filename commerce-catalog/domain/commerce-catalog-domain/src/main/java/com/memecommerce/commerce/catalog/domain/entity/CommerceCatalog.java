package com.memecommerce.commerce.catalog.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CommerceCatalog {

  private final String id;
  private final String sourceId;
  private final CommerceCatalogSourceType sourceType;
  private final CommerceCatalogType catalogType;
  private final CommerceCatalogStatus status;
  private final String catalogStatus;
  private final String sourceStatus;
  private final String ownerSub;
  private final String ownerEmojiItemKey;
  private final String name;
  private final String description;
  private final String thumbnailKey;
  private final BigDecimal price;
  private final List<CatalogTag> tags;
  private final Long viewCount;
  private final boolean searchable;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Long ver;

  private CommerceCatalog(
      String id,
      String sourceId,
      CommerceCatalogSourceType sourceType,
      CommerceCatalogType catalogType,
      CommerceCatalogStatus status,
      String catalogStatus,
      String sourceStatus,
      String ownerSub,
      String ownerEmojiItemKey,
      String name,
      String description,
      String thumbnailKey,
      BigDecimal price,
      List<CatalogTag> tags,
      Long viewCount,
      boolean searchable,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      Long ver
  ) {
    this.id = id;
    this.sourceId = sourceId;
    this.sourceType = sourceType;
    this.catalogType = catalogType == null ? CommerceCatalogType.ALL : catalogType;
    this.status = requireStatus(status);
    this.catalogStatus = catalogStatus;
    this.sourceStatus = sourceStatus;
    this.ownerSub = ownerSub;
    this.ownerEmojiItemKey = ownerEmojiItemKey;
    this.name = name;
    this.description = description;
    this.thumbnailKey = thumbnailKey;
    this.price = price;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.viewCount = viewCount == null ? 0L : viewCount;
    this.searchable = searchable;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.ver = ver;
  }

  public String getId() {
    return id;
  }

  public String getSourceId() {
    return sourceId;
  }

  public CommerceCatalogSourceType getSourceType() {
    return sourceType;
  }

  public CommerceCatalogType getCatalogType() {
    return catalogType;
  }

  public CommerceCatalogStatus getStatus() {
    return status;
  }

  public String getCatalogStatus() {
    return catalogStatus;
  }

  public String getSourceStatus() {
    return sourceStatus;
  }

  public String getOwnerSub() {
    return ownerSub;
  }

  public String getOwnerEmojiItemKey() {
    return ownerEmojiItemKey;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public String getThumbnailKey() {
    return thumbnailKey;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public List<CatalogTag> getTags() {
    return tags;
  }

  public Long getViewCount() {
    return viewCount;
  }

  public boolean isSearchable() {
    return searchable;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Instant getSaleStartAt() {
    return saleStartAt;
  }

  public Instant getSaleEndAt() {
    return saleEndAt;
  }

  public Long getVer() {
    return ver;
  }

  public static String idOf(CommerceCatalogSourceType sourceType, String sourceId) {
    if (sourceType == null || sourceId == null || sourceId.isBlank()) {
      throw new IllegalArgumentException("Commerce catalog id requires source type and source id.");
    }

    return sourceType.getCode() + "#" + sourceId.trim();
  }

  public static String catalogStatusOf(
      CommerceCatalogType catalogType,
      CommerceCatalogStatus status
  ) {
    CommerceCatalogStatus resolvedStatus = requireStatus(status);
    CommerceCatalogType resolvedType = catalogType == null
        ? CommerceCatalogType.ALL
        : catalogType;

    return resolvedType.getCode() + "#" + resolvedStatus.getCode();
  }

  public static String catalogStatusOf(
      CommerceCatalogType catalogType,
      String status
  ) {
    return catalogStatusOf(catalogType, CommerceCatalogStatus.fromCode(status));
  }

  public static String sourceStatusOf(
      CommerceCatalogSourceType sourceType,
      CommerceCatalogStatus status
  ) {
    if (sourceType == null) {
      throw new IllegalArgumentException("Commerce catalog source status requires source type.");
    }

    CommerceCatalogStatus resolvedStatus = requireStatus(status);
    return sourceType.getCode() + "#" + resolvedStatus.getCode();
  }

  public static String sourceStatusOf(
      CommerceCatalogSourceType sourceType,
      String status
  ) {
    return sourceStatusOf(sourceType, CommerceCatalogStatus.fromCode(status));
  }

  public static String ownerEmojiItemKeyOf(String ownerSub) {
    if (ownerSub == null || ownerSub.isBlank()) {
      throw new IllegalArgumentException("Commerce catalog owner sub is required.");
    }

    return ownerSub.trim() + "#" + CommerceCatalogType.EMOJI_ITEM.getCode();
  }

  private static CommerceCatalogStatus requireStatus(CommerceCatalogStatus status) {
    if (status == null) {
      throw new IllegalArgumentException("Commerce catalog status is required.");
    }

    return status;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .sourceId(sourceId)
        .sourceType(sourceType)
        .catalogType(catalogType)
        .status(status)
        .catalogStatus(catalogStatus)
        .sourceStatus(sourceStatus)
        .ownerSub(ownerSub)
        .ownerEmojiItemKey(ownerEmojiItemKey)
        .name(name)
        .description(description)
        .thumbnailKey(thumbnailKey)
        .price(price)
        .tags(tags)
        .viewCount(viewCount)
        .searchable(searchable)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .ver(ver);
  }

  public static final class Builder {

    private String id;
    private String sourceId;
    private CommerceCatalogSourceType sourceType;
    private CommerceCatalogType catalogType;
    private CommerceCatalogStatus status;
    private String catalogStatus;
    private String sourceStatus;
    private String ownerSub;
    private String ownerEmojiItemKey;
    private String name;
    private String description;
    private String thumbnailKey;
    private BigDecimal price;
    private List<CatalogTag> tags;
    private Long viewCount;
    private Boolean searchable;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant saleStartAt;
    private Instant saleEndAt;
    private Long ver;

    private Builder() {
    }

    public Builder id(String value) {
      this.id = value;
      return this;
    }

    public Builder sourceId(String value) {
      this.sourceId = value;
      return this;
    }

    public Builder sourceType(CommerceCatalogSourceType value) {
      this.sourceType = value;
      return this;
    }

    public Builder sourceType(String value) {
      this.sourceType = CommerceCatalogSourceType.fromCode(value);
      return this;
    }

    public Builder catalogType(CommerceCatalogType value) {
      this.catalogType = value;
      return this;
    }

    public Builder catalogType(String value) {
      this.catalogType = CommerceCatalogType.fromCode(value);
      return this;
    }

    public Builder status(CommerceCatalogStatus value) {
      this.status = value;
      return this;
    }

    public Builder status(String value) {
      this.status = CommerceCatalogStatus.fromCode(value);
      return this;
    }

    public Builder catalogStatus(String value) {
      this.catalogStatus = value;
      return this;
    }

    public Builder sourceStatus(String value) {
      this.sourceStatus = value;
      return this;
    }

    public Builder ownerSub(String value) {
      this.ownerSub = value;
      return this;
    }

    public Builder ownerEmojiItemKey(String value) {
      this.ownerEmojiItemKey = value;
      return this;
    }

    public Builder name(String value) {
      this.name = value;
      return this;
    }

    public Builder description(String value) {
      this.description = value;
      return this;
    }

    public Builder thumbnailKey(String value) {
      this.thumbnailKey = value;
      return this;
    }

    public Builder price(BigDecimal value) {
      this.price = value;
      return this;
    }

    public Builder tags(List<CatalogTag> value) {
      this.tags = value;
      return this;
    }

    public Builder viewCount(Long value) {
      this.viewCount = value;
      return this;
    }

    public Builder searchable(boolean value) {
      this.searchable = value;
      return this;
    }

    public Builder createdAt(Instant value) {
      this.createdAt = value;
      return this;
    }

    public Builder updatedAt(Instant value) {
      this.updatedAt = value;
      return this;
    }

    public Builder saleStartAt(Instant value) {
      this.saleStartAt = value;
      return this;
    }

    public Builder saleEndAt(Instant value) {
      this.saleEndAt = value;
      return this;
    }

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public CommerceCatalog build() {
      CommerceCatalogSourceType resolvedSourceType = sourceType;
      String resolvedSourceId = sourceId;
      CommerceCatalogStatus resolvedStatus = requireStatus(status);
      CommerceCatalogType resolvedCatalogType = catalogType == null
          ? CommerceCatalogType.ALL
          : catalogType;

      String resolvedId = id == null
          ? idOf(resolvedSourceType, resolvedSourceId)
          : id;

      String resolvedCatalogStatus = catalogStatus == null
          ? catalogStatusOf(resolvedCatalogType, resolvedStatus)
          : catalogStatus;

      String resolvedSourceStatus = sourceStatus == null
          ? sourceStatusOf(resolvedSourceType, resolvedStatus)
          : sourceStatus;

      String resolvedOwnerEmojiItemKey =
          ownerEmojiItemKey == null && resolvedCatalogType == CommerceCatalogType.EMOJI_ITEM
              ? ownerEmojiItemKeyOf(ownerSub)
              : ownerEmojiItemKey;

      boolean resolvedSearchable = searchable == null
          ? resolvedStatus.isSearchable()
          : searchable;

      return new CommerceCatalog(
          resolvedId,
          resolvedSourceId,
          resolvedSourceType,
          resolvedCatalogType,
          resolvedStatus,
          resolvedCatalogStatus,
          resolvedSourceStatus,
          ownerSub,
          resolvedOwnerEmojiItemKey,
          name,
          description,
          thumbnailKey,
          price,
          tags,
          viewCount,
          resolvedSearchable,
          createdAt,
          updatedAt,
          saleStartAt,
          saleEndAt,
          ver
      );
    }
  }
}