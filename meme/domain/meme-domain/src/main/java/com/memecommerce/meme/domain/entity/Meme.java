package com.memecommerce.meme.domain.entity;

import java.time.Instant;

public final class Meme {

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

  private Meme(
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

  public String getId() {
    return id;
  }

  public Long getVer() {
    return ver;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public boolean getHighlight() {
    return highlight;
  }

  public MemeStatus getStatus() {
    return status;
  }

  public Boolean getAllowDerivative() {
    return allowDerivative;
  }

  public Boolean getAllowCommercialUse() {
    return allowCommercialUse;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Boolean getIsDeleted() {
    return isDeleted;
  }

  public Instant getDeletedAt() {
    return deletedAt;
  }

  public boolean isDeleted() {
    return Boolean.TRUE.equals(isDeleted);
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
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
        .deletedAt(deletedAt);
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

    private Builder() {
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

    public Meme build() {
      return new Meme(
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