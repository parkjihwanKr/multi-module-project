package com.memecommerce.emoji.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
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
  private final Instant createdAt;
  private final Instant updatedAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String ownerSub;
  private final String primaryImageKey;
  private final List<EmojiImageRef> emojiImageRefs;
  private final boolean isDerivative;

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
  public boolean isDerivative(){
    return isDerivative;
  }

  public static final class Builder {
    private String id;
    private String name;
    private String description;
    private EmojiPackStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String ownerSub;
    private String primaryImageKey;
    private List<EmojiImageRef> emojiImageRefs;
    private boolean isDerivative;
    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder name(String v) {
      this.name = v;
      return this;
    }

    public Builder description(String v) {
      this.description = v;
      return this;
    }

    public Builder status(EmojiPackStatus v) {
      this.status = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder isDeleted(boolean v) {
      this.isDeleted = v;
      return this;
    }

    public Builder deletedAt(Instant v) {
      this.deletedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public Builder ownerSub(String v) {
      this.ownerSub = v;
      return this;
    }

    public Builder primaryImageKey(String v) {
      this.primaryImageKey = v;
      return this;
    }

    public Builder emojiImageRefs(List<EmojiImageRef> v) {
      this.emojiImageRefs = v;
      return this;
    }

    public Builder isDerivative(boolean v) {
      this.isDerivative = v;
      return this;
    }

    public EmojiPack build() {
      return new EmojiPack(
          id,
          name,
          description,
          status,
          createdAt,
          updatedAt,
          isDeleted,
          deletedAt,
          ver,
          ownerSub,
          primaryImageKey,
          emojiImageRefs,
          isDerivative
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .name(name)
        .description(description)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver)
        .ownerSub(ownerSub)
        .primaryImageKey(primaryImageKey)
        .emojiImageRefs(emojiImageRefs)
        .isDerivative(isDerivative);
  }
}
