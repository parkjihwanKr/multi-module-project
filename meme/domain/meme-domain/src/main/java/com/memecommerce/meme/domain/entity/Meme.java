package com.memecommerce.meme.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = Meme.Builder.class)
public final class Meme {
  public static final String GSI_STATUS_UPDATED_AT = "gsi_status_updatedAt";

  private final String id;
  private final String ownerSub;
  private final String ownerNickname;
  private final String name;
  private final String description;
  private final boolean highlight;
  private final MemeStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Boolean isDeleted;
  private final Instant deletedAt;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("ownerSub")
  public String getOwnerSub() {
    return ownerSub;
  }

  @DynamoDbAttribute("ownerNickname")
  public String getOwnerNickname() {
    return ownerNickname;
  }

  @DynamoDbAttribute("name")
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("description")
  public String getDescription() {
    return description;
  }

  @DynamoDbAttribute("highlight")
  public boolean getHighlight() {
    return highlight;
  }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(MemeStatusConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = GSI_STATUS_UPDATED_AT)
  public MemeStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = GSI_STATUS_UPDATED_AT)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("isDeleted")
  public Boolean getIsDeleted() {
    return isDeleted;
  }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() {
    return deletedAt;
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .name(name)
        .description(description)
        .highlight(highlight)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt);
  }

  public static final class Builder {
    private String id;
    private String ownerSub;
    private String ownerNickname;
    private String name;
    private String description;
    private boolean highlight;
    private MemeStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Boolean isDeleted;
    private Instant deletedAt;

    public Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder ownerSub(String ownerSub) {
      this.ownerSub = ownerSub;
      return this;
    }

    public Builder ownerNickname(String ownerNickname) {
      this.ownerNickname = ownerNickname;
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

    public Builder status(MemeStatus status) {
      this.status = status;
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

    public Builder highlight(boolean highlight) {
      this.highlight = highlight;
      return this;
    }

    public Builder isDeleted(Boolean isDeleted) {
      this.isDeleted = isDeleted;
      return this;
    }

    public Builder deletedAt(Instant deletedAt) {
      this.deletedAt = deletedAt;
      return this;
    }

    public Meme build() {
      return new Meme(
          id,
          ownerSub,
          ownerNickname,
          name,
          description,
          highlight,
          status,
          createdAt,
          updatedAt,
          isDeleted,
          deletedAt);
    }

    public static Builder builder() {
      return new Builder();
    }
  }
}