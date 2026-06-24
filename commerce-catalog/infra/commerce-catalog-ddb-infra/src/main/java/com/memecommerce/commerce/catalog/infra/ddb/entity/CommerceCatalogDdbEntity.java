package com.memecommerce.commerce.catalog.infra.ddb.entity;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.infra.ddb.converter.CatalogTagListConverter;
import com.memecommerce.commerce.catalog.infra.ddb.converter.CommerceCatalogSourceTypeConverter;
import com.memecommerce.commerce.catalog.infra.ddb.converter.CommerceCatalogStatusConverter;
import com.memecommerce.commerce.catalog.infra.ddb.converter.CommerceCatalogTypeConverter;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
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

@DynamoDbImmutable(builder = CommerceCatalogDdbEntity.Builder.class)
public final class CommerceCatalogDdbEntity {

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

  private CommerceCatalogDdbEntity(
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
    this.status = status;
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

  public static CommerceCatalogDdbEntity from(CommerceCatalog domain) {
    return builder()
        .id(domain.getId())
        .sourceId(domain.getSourceId())
        .sourceType(domain.getSourceType())
        .catalogType(domain.getCatalogType())
        .status(domain.getStatus())
        .catalogStatus(domain.getCatalogStatus())
        .sourceStatus(domain.getSourceStatus())
        .ownerSub(domain.getOwnerSub())
        .ownerEmojiItemKey(domain.getOwnerEmojiItemKey())
        .name(domain.getName())
        .description(domain.getDescription())
        .thumbnailKey(domain.getThumbnailKey())
        .price(domain.getPrice())
        .tags(domain.getTags())
        .viewCount(domain.getViewCount())
        .searchable(domain.isSearchable())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .saleStartAt(domain.getSaleStartAt())
        .saleEndAt(domain.getSaleEndAt())
        .ver(domain.getVer())
        .build();
  }

  public CommerceCatalog toDomain() {
    return CommerceCatalog.builder()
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
        .ver(ver)
        .build();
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
  @DynamoDbSecondaryPartitionKey(indexNames = SOURCE_TYPE_UPDATED_AT_INDEX)
  public CommerceCatalogSourceType getSourceType() {
    return sourceType;
  }

  @DynamoDbAttribute("catalogType")
  @DynamoDbConvertedBy(CommerceCatalogTypeConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = CATALOG_TYPE_UPDATED_AT_INDEX)
  public CommerceCatalogType getCatalogType() {
    return catalogType;
  }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(CommerceCatalogStatusConverter.class)
  public CommerceCatalogStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("catalogStatus")
  @DynamoDbSecondaryPartitionKey(indexNames = CATALOG_STATUS_UPDATED_AT_INDEX)
  public String getCatalogStatus() {
    return catalogStatus;
  }

  @DynamoDbAttribute("sourceStatus")
  @DynamoDbSecondaryPartitionKey(indexNames = SOURCE_STATUS_UPDATED_AT_INDEX)
  public String getSourceStatus() {
    return sourceStatus;
  }

  @DynamoDbAttribute("ownerSub")
  public String getOwnerSub() {
    return ownerSub;
  }

  @DynamoDbAttribute("ownerEmojiItemKey")
  @DynamoDbSecondaryPartitionKey(indexNames = OWNER_EMOJI_ITEM_UPDATED_AT_INDEX)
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
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = {
      CATALOG_TYPE_UPDATED_AT_INDEX,
      SOURCE_TYPE_UPDATED_AT_INDEX,
      CATALOG_STATUS_UPDATED_AT_INDEX,
      SOURCE_STATUS_UPDATED_AT_INDEX,
      OWNER_EMOJI_ITEM_UPDATED_AT_INDEX
  })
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

  public static Builder builder() {
    return new Builder();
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

    public Builder() {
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

    public Builder catalogType(CommerceCatalogType value) {
      this.catalogType = value;
      return this;
    }

    public Builder status(CommerceCatalogStatus value) {
      this.status = value;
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

    public CommerceCatalogDdbEntity build() {
      return new CommerceCatalogDdbEntity(
          id,
          sourceId,
          sourceType,
          catalogType,
          status,
          catalogStatus,
          sourceStatus,
          ownerSub,
          ownerEmojiItemKey,
          name,
          description,
          thumbnailKey,
          price,
          tags,
          viewCount,
          searchable == null ? false : searchable,
          createdAt,
          updatedAt,
          saleStartAt,
          saleEndAt,
          ver
      );
    }
  }
}