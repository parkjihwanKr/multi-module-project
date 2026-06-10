package com.memecommerce.commerce.catalog.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.domain.catalog.CatalogTagListConverter;
import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = CommerceCatalog.Builder.class)
public final class CommerceCatalog {

  public static final String CATALOG_TYPE_UPDATED_AT_INDEX = "CatalogTypeUpdatedAtIndex";
  public static final String SOURCE_TYPE_UPDATED_AT_INDEX = "SourceTypeUpdatedAtIndex";
  public static final String CATALOG_STATUS_UPDATED_AT_INDEX = "CatalogStatusUpdatedAtIndex";
  public static final String SOURCE_STATUS_UPDATED_AT_INDEX = "SourceStatusUpdatedAtIndex";
  public static final String OWNER_EMOJI_ITEM_UPDATED_AT_INDEX = "OwnerEmojiItemUpdatedAtIndex";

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

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("sourceId")
  public String getSourceId() {
    return sourceId;
  }

  @DynamoDbAttribute("sourceType")
  @DynamoDbConvertedBy(CommerceCatalogSourceTypeConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = { SOURCE_TYPE_UPDATED_AT_INDEX })
  public CommerceCatalogSourceType getSourceType() {
    return sourceType;
  }

  @DynamoDbAttribute("catalogType")
  @DynamoDbConvertedBy(CommerceCatalogTypeConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = { CATALOG_TYPE_UPDATED_AT_INDEX })
  public CommerceCatalogType getCatalogType() {
    return catalogType;
  }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(CommerceCatalogStatusConverter.class)
  public CommerceCatalogStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("catalogStatus")
  @DynamoDbSecondaryPartitionKey(indexNames = { CATALOG_STATUS_UPDATED_AT_INDEX })
  public String getCatalogStatus() {
    return catalogStatus;
  }

  @DynamoDbAttribute("sourceStatus")
  @DynamoDbSecondaryPartitionKey(indexNames = { SOURCE_STATUS_UPDATED_AT_INDEX })
  public String getSourceStatus() {
    return sourceStatus;
  }

  @DynamoDbAttribute("ownerSub")
  public String getOwnerSub() {
    return ownerSub;
  }

  @DynamoDbAttribute("ownerEmojiItemKey")
  @DynamoDbSecondaryPartitionKey(indexNames = { OWNER_EMOJI_ITEM_UPDATED_AT_INDEX })
  public String getOwnerEmojiItemKey() {
    return ownerEmojiItemKey;
  }

  @DynamoDbAttribute("name")
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("description")
  public String getDescription() {
    return description;
  }

  @DynamoDbAttribute("thumbnailKey")
  public String getThumbnailKey() {
    return thumbnailKey;
  }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() {
    return price;
  }

  @DynamoDbAttribute("tags")
  @DynamoDbConvertedBy(CatalogTagListConverter.class)
  public List<CatalogTag> getTags() {
    return tags;
  }

  @DynamoDbAttribute("viewCount")
  public Long getViewCount() {
    return viewCount;
  }

  @DynamoDbAttribute("searchable")
  public boolean isSearchable() {
    return searchable;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbSecondarySortKey(indexNames = {
      CATALOG_TYPE_UPDATED_AT_INDEX,
      SOURCE_TYPE_UPDATED_AT_INDEX,
      CATALOG_STATUS_UPDATED_AT_INDEX,
      SOURCE_STATUS_UPDATED_AT_INDEX,
      OWNER_EMOJI_ITEM_UPDATED_AT_INDEX
  })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("saleStartAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getSaleStartAt() {
    return saleStartAt;
  }

  @DynamoDbAttribute("saleEndAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getSaleEndAt() {
    return saleEndAt;
  }

  @DynamoDbAttribute("ver")
  @DynamoDbVersionAttribute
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
    private Instant createdAt, updatedAt, saleStartAt, saleEndAt;
    private Long ver;

    public Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder sourceId(String sourceId) {
      this.sourceId = sourceId;
      return this;
    }

    public Builder sourceType(CommerceCatalogSourceType sourceType) {
      this.sourceType = sourceType;
      return this;
    }

    public Builder sourceType(String sourceType) {
      this.sourceType = CommerceCatalogSourceType.fromCode(sourceType);
      return this;
    }

    public Builder catalogType(CommerceCatalogType catalogType) {
      this.catalogType = catalogType;
      return this;
    }

    public Builder catalogType(String catalogType) {
      this.catalogType = CommerceCatalogType.fromCode(catalogType);
      return this;
    }

    public Builder status(CommerceCatalogStatus status) {
      this.status = status;
      return this;
    }

    public Builder status(String status) {
      this.status = CommerceCatalogStatus.fromCode(status);
      return this;
    }

    public Builder catalogStatus(String catalogStatus) {
      this.catalogStatus = catalogStatus;
      return this;
    }

    public Builder sourceStatus(String sourceStatus) {
      this.sourceStatus = sourceStatus;
      return this;
    }

    public Builder ownerSub(String ownerSub) {
      this.ownerSub = ownerSub;
      return this;
    }

    public Builder ownerEmojiItemKey(String ownerEmojiItemKey) {
      this.ownerEmojiItemKey = ownerEmojiItemKey;
      return this;
    }

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder description(String description) {
      this.description = description;
      return this;
    }

    public Builder thumbnailKey(String thumbnailKey) {
      this.thumbnailKey = thumbnailKey;
      return this;
    }

    public Builder price(BigDecimal price) {
      this.price = price;
      return this;
    }

    public Builder tags(List<CatalogTag> tags) {
      this.tags = tags;
      return this;
    }

    public Builder viewCount(Long viewCount) {
      this.viewCount = viewCount;
      return this;
    }

    public Builder searchable(boolean searchable) {
      this.searchable = searchable;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder saleStartAt(Instant saleStartAt) {
      this.saleStartAt = saleStartAt;
      return this;
    }

    public Builder saleEndAt(Instant saleEndAt) {
      this.saleEndAt = saleEndAt;
      return this;
    }

    public Builder ver(Long ver) {
      this.ver = ver;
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