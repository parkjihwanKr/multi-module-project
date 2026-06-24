package com.memecommerce.meme.infra.ddb.entity;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import com.memecommerce.meme.infra.ddb.converter.MemeStatusConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = MemeDdbEntity.Builder.class)
public final class MemeDdbEntity {

  public static final String GSI_STATUS_UPDATED_AT = "gsi_status_updatedAt";

  private final String id;
  private final Long ver;
  private final String name;
  private final String description;
  private final boolean highlight;
  private final MemeStatus status;
  private final Boolean allowDerivative;
  private final Boolean allowCommercialUse;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Boolean isDeleted;
  private final Instant deletedAt;

  private MemeDdbEntity(
      String id,
      Long ver,
      String name,
      String description,
      boolean highlight,
      MemeStatus status,
      Boolean allowDerivative,
      Boolean allowCommercialUse,
      Instant createdAt,
      Instant updatedAt,
      Boolean isDeleted,
      Instant deletedAt
  ) {
    this.id = id;
    this.ver = ver;
    this.name = name;
    this.description = description;
    this.highlight = highlight;
    this.status = status;
    this.allowDerivative = allowDerivative;
    this.allowCommercialUse = allowCommercialUse;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.isDeleted = isDeleted;
    this.deletedAt = deletedAt;
  }

  public static MemeDdbEntity from(Meme domain) {
    return builder()
        .id(domain.getId())
        .ver(domain.getVer())
        .name(domain.getName())
        .description(domain.getDescription())
        .highlight(domain.getHighlight())
        .status(domain.getStatus())
        .allowDerivative(domain.getAllowDerivative())
        .allowCommercialUse(domain.getAllowCommercialUse())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .isDeleted(domain.getIsDeleted())
        .deletedAt(domain.getDeletedAt())
        .build();
  }

  public Meme toDomain() {
    return Meme.builder()
        .id(id)
        .ver(ver)
        .name(name)
        .description(description)
        .highlight(highlight)
        .status(status)
        .allowDerivative(allowDerivative)
        .allowCommercialUse(allowCommercialUse)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .build();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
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

  @DynamoDbSecondaryPartitionKey(indexNames = GSI_STATUS_UPDATED_AT)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(MemeStatusConverter.class)
  public MemeStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("allowDerivative")
  public Boolean getAllowDerivative() {
    return allowDerivative;
  }

  @DynamoDbAttribute("allowCommercialUse")
  public Boolean getAllowCommercialUse() {
    return allowCommercialUse;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbSecondarySortKey(indexNames = GSI_STATUS_UPDATED_AT)
  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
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

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {

    private String id;
    private Long ver;
    private String name;
    private String description;
    private boolean highlight;
    private MemeStatus status;
    private Boolean allowDerivative;
    private Boolean allowCommercialUse;
    private Instant createdAt;
    private Instant updatedAt;
    private Boolean isDeleted;
    private Instant deletedAt;

    public Builder() {
    }

    public Builder id(String value) {
      this.id = value;
      return this;
    }

    public Builder ver(Long value) {
      this.ver = value;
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

    public Builder highlight(boolean value) {
      this.highlight = value;
      return this;
    }

    public Builder status(MemeStatus value) {
      this.status = value;
      return this;
    }

    public Builder allowDerivative(Boolean value) {
      this.allowDerivative = value;
      return this;
    }

    public Builder allowCommercialUse(Boolean value) {
      this.allowCommercialUse = value;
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

    public Builder isDeleted(Boolean value) {
      this.isDeleted = value;
      return this;
    }

    public Builder deletedAt(Instant value) {
      this.deletedAt = value;
      return this;
    }

    public MemeDdbEntity build() {
      return new MemeDdbEntity(
          id,
          ver,
          name,
          description,
          highlight,
          status,
          allowDerivative,
          allowCommercialUse,
          createdAt,
          updatedAt,
          isDeleted,
          deletedAt
      );
    }
  }
}