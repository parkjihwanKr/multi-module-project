package com.memecommerce.emoji.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.domain.catalog.CatalogTagListConverter;
import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = EmojiPack.Builder.class)
public final class EmojiPack {

  public static final String STATUS_CREATED_AT_INDEX = "StatusCreatedAtIndex";
  public static final String OWNER_SUB_CREATED_AT_INDEX = "OwnerSubCreatedAtIndex";

  private final String id;
  private final String name;
  private final String description;
  private final EmojiPackStatus status;
  private final EmojiPackStatus previousStatus;
  private final List<CatalogTag> tags;
  private final BigDecimal price;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String ownerSub;
  private final String primaryImageKey;
  private final List<EmojiImageRef> emojiImageRefs;
  private final boolean isDerivative;
  private final boolean searchable;
  private final Long searchBoostScore;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("name")
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("description")
  public String getDescription() {
    return description;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(EmojiPackStatusConverter.class)
  public EmojiPackStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("previousStatus")
  @DynamoDbConvertedBy(EmojiPackStatusConverter.class)
  public EmojiPackStatus getPreviousStatus() {
    return status;
  }

  @DynamoDbAttribute("tags")
  @DynamoDbConvertedBy(CatalogTagListConverter.class)
  public List<CatalogTag> getTags() {
    return tags;
  }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() {
    return price;
  }

  @DynamoDbSecondarySortKey(indexNames = {
      STATUS_CREATED_AT_INDEX,
      OWNER_SUB_CREATED_AT_INDEX
  })
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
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

  @DynamoDbAttribute("isDeleted")
  public boolean getIsDeleted() {
    return isDeleted;
  }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() {
    return deletedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = OWNER_SUB_CREATED_AT_INDEX)
  @DynamoDbAttribute("ownerSub")
  public String getOwnerSub() {
    return ownerSub;
  }

  @DynamoDbAttribute("primaryImageKey")
  public String getPrimaryImageKey() {
    return primaryImageKey;
  }

  @DynamoDbAttribute("emojiImageRefs")
  public List<EmojiImageRef> getEmojiImageRefs() {
    return emojiImageRefs;
  }

  @DynamoDbAttribute("isDerivative")
  public boolean isDerivative() {
    return isDerivative;
  }

  @DynamoDbAttribute("searchable")
  public boolean isSearchable() {
    return searchable;
  }

  @DynamoDbAttribute("searchBoostScore")
  public Long getSearchBoostScore() {
    return searchBoostScore;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .name(name)
        .description(description)
        .previousStatus(previousStatus)
        .status(status)
        .tags(tags)
        .price(price)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver)
        .ownerSub(ownerSub)
        .primaryImageKey(primaryImageKey)
        .emojiImageRefs(emojiImageRefs)
        .isDerivative(isDerivative)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore);
  }

  public static final class Builder {
    private String id;
    private String name;
    private String description;
    private EmojiPackStatus status, previousStatus;
    private List<CatalogTag> tags;
    private BigDecimal price;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant saleStartAt;
    private Instant saleEndAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String ownerSub;
    private String primaryImageKey;
    private List<EmojiImageRef> emojiImageRefs;
    private boolean isDerivative;
    private boolean searchable;
    private Long searchBoostScore;

    public Builder() {
    }

    public Builder id(String value) {
      this.id = value;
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

    public Builder status(EmojiPackStatus value) {
      this.status = value;
      return this;
    }

    public Builder previousStatus(EmojiPackStatus value) {
      this.previousStatus = value;
      return this;
    }

    public Builder tags(List<CatalogTag> values) {
      this.tags = values;
      return this;
    }

    public Builder price(BigDecimal value) {
      this.price = value;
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

    public Builder isDeleted(boolean value) {
      this.isDeleted = value;
      return this;
    }

    public Builder deletedAt(Instant value) {
      this.deletedAt = value;
      return this;
    }

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public Builder ownerSub(String value) {
      this.ownerSub = value;
      return this;
    }

    public Builder primaryImageKey(String value) {
      this.primaryImageKey = value;
      return this;
    }

    public Builder emojiImageRefs(List<EmojiImageRef> values) {
      this.emojiImageRefs = values;
      return this;
    }

    public Builder isDerivative(boolean value) {
      this.isDerivative = value;
      return this;
    }

    public Builder searchable(boolean value) {
      this.searchable = value;
      return this;
    }

    public Builder searchBoostScore(Long value) {
      this.searchBoostScore = value;
      return this;
    }

    public EmojiPack build() {
      return new EmojiPack(
          id,
          name,
          description,
          status,
          previousStatus,
          immutableList(tags),
          price,
          createdAt,
          updatedAt,
          saleStartAt,
          saleEndAt,
          isDeleted,
          deletedAt,
          ver,
          ownerSub,
          primaryImageKey,
          immutableList(emojiImageRefs),
          isDerivative,
          searchable,
          searchBoostScore
      );
    }

    private static <T> List<T> immutableList(List<T> values) {
      return values == null
          ? List.of()
          : List.copyOf(values);
    }
  }
}
