package com.memecommerce.memeemoji.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class MemeEmojiPack {

  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final MemeEmojiPackStatus status;
  private final MemeEmojiPackStatus previousStatus;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final Boolean draftApprovedByAdmin;
  private final Boolean draftApprovedByIllustrator;
  private final Boolean draftRejected;
  private final Boolean finalApprovedByAdmin;
  private final Boolean finalApprovedByOwner;
  private final Boolean finalRejected;
  private final MemeEmojiPackCancelReason reason;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final List<CatalogTag> tags;
  private final Boolean searchable;
  private final Long searchBoostScore;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Integer requestLimit;

  private MemeEmojiPack(
      String id,
      String memeId,
      String emojiId,
      String name,
      String description,
      String details,
      BigDecimal price,
      BigDecimal fee,
      MemeEmojiPackStatus status,
      MemeEmojiPackStatus previousStatus,
      Instant createdAt,
      Instant updatedAt,
      Boolean isDeleted,
      Instant deletedAt,
      Long ver,
      String ownerSub,
      String emojiIllustrator,
      Boolean draftApprovedByAdmin,
      Boolean draftApprovedByIllustrator,
      Boolean draftRejected,
      Boolean finalApprovedByAdmin,
      Boolean finalApprovedByOwner,
      Boolean finalRejected,
      MemeEmojiPackCancelReason reason,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      List<CatalogTag> tags,
      Boolean searchable,
      Long searchBoostScore,
      Instant saleStartAt,
      Instant saleEndAt,
      Integer requestLimit
  ) {
    this.id = id;
    this.memeId = memeId;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.details = details;
    this.price = price;
    this.fee = fee;
    this.status = status;
    this.previousStatus = previousStatus;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.isDeleted = isDeleted;
    this.deletedAt = deletedAt;
    this.ver = ver;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.draftApprovedByAdmin = draftApprovedByAdmin;
    this.draftApprovedByIllustrator = draftApprovedByIllustrator;
    this.draftRejected = draftRejected;
    this.finalApprovedByAdmin = finalApprovedByAdmin;
    this.finalApprovedByOwner = finalApprovedByOwner;
    this.finalRejected = finalRejected;
    this.reason = reason;
    this.memeEmojiImageRefs = immutableList(memeEmojiImageRefs);
    this.tags = immutableList(tags);
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.requestLimit = requestLimit;
  }

  public String getId() {
    return id;
  }

  public String getMemeId() {
    return memeId;
  }

  public String getEmojiId() {
    return emojiId;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public String getDetails() {
    return details;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public BigDecimal getFee() {
    return fee;
  }

  public MemeEmojiPackStatus getStatus() {
    return status;
  }

  public MemeEmojiPackStatus getPreviousStatus() {
    return previousStatus;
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

  public Long getVer() {
    return ver;
  }

  public String getOwnerSub() {
    return ownerSub;
  }

  public String getEmojiIllustrator() {
    return emojiIllustrator;
  }

  public Boolean getDraftApprovedByAdmin() {
    return draftApprovedByAdmin;
  }

  public Boolean getDraftApprovedByIllustrator() {
    return draftApprovedByIllustrator;
  }

  public Boolean getDraftRejected() {
    return draftRejected;
  }

  public Boolean getFinalApprovedByAdmin() {
    return finalApprovedByAdmin;
  }

  public Boolean getFinalApprovedByOwner() {
    return finalApprovedByOwner;
  }

  public Boolean getFinalRejected() {
    return finalRejected;
  }

  public MemeEmojiPackCancelReason getReason() {
    return reason;
  }

  public List<MemeEmojiImageRef> getMemeEmojiImageRefs() {
    return memeEmojiImageRefs;
  }

  public MemeEmojiImageRef getPrimaryImageRef() {
    return memeEmojiImageRefs.stream()
        .filter(MemeEmojiImageRef::isPrimary)
        .findFirst()
        .orElse(null);
  }

  public List<CatalogTag> getTags() {
    return tags;
  }

  public Boolean isSearchable() {
    return searchable;
  }

  public Long getSearchBoostScore() {
    return searchBoostScore;
  }

  public Instant getSaleStartAt() {
    return saleStartAt;
  }

  public Instant getSaleEndAt() {
    return saleEndAt;
  }

  public Integer getRequestLimit() {
    return requestLimit;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .price(price)
        .fee(fee)
        .status(status)
        .previousStatus(previousStatus)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver)
        .ownerSub(ownerSub)
        .emojiIllustrator(emojiIllustrator)
        .draftApprovedByAdmin(draftApprovedByAdmin)
        .draftApprovedByIllustrator(draftApprovedByIllustrator)
        .draftRejected(draftRejected)
        .finalApprovedByAdmin(finalApprovedByAdmin)
        .finalApprovedByOwner(finalApprovedByOwner)
        .finalRejected(finalRejected)
        .reason(reason)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .requestLimit(requestLimit);
  }

  private static <T> List<T> immutableList(List<T> values) {
    return values == null ? List.of() : List.copyOf(values);
  }

  public static final class Builder {

    private String id;
    private String memeId;
    private String emojiId;
    private String name;
    private String description;
    private String details;
    private BigDecimal price;
    private BigDecimal fee;
    private MemeEmojiPackStatus status;
    private MemeEmojiPackStatus previousStatus;
    private Instant createdAt;
    private Instant updatedAt;
    private Boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String ownerSub;
    private String emojiIllustrator;
    private Boolean draftApprovedByAdmin;
    private Boolean draftApprovedByIllustrator;
    private Boolean draftRejected;
    private Boolean finalApprovedByAdmin;
    private Boolean finalApprovedByOwner;
    private Boolean finalRejected;
    private MemeEmojiPackCancelReason reason;
    private List<MemeEmojiImageRef> memeEmojiImageRefs;
    private List<CatalogTag> tags;
    private Boolean searchable;
    private Long searchBoostScore;
    private Instant saleStartAt;
    private Instant saleEndAt;
    private Integer requestLimit;

    private Builder() {
    }

    public Builder id(String value) {
      this.id = value;
      return this;
    }

    public Builder memeId(String value) {
      this.memeId = value;
      return this;
    }

    public Builder emojiId(String value) {
      this.emojiId = value;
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

    public Builder details(String value) {
      this.details = value;
      return this;
    }

    public Builder price(BigDecimal value) {
      this.price = value;
      return this;
    }

    public Builder fee(BigDecimal value) {
      this.fee = value;
      return this;
    }

    public Builder status(MemeEmojiPackStatus value) {
      this.status = value;
      return this;
    }

    public Builder previousStatus(MemeEmojiPackStatus value) {
      this.previousStatus = value;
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

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public Builder ownerSub(String value) {
      this.ownerSub = value;
      return this;
    }

    public Builder emojiIllustrator(String value) {
      this.emojiIllustrator = value;
      return this;
    }

    public Builder draftApprovedByAdmin(Boolean value) {
      this.draftApprovedByAdmin = value;
      return this;
    }

    public Builder draftApprovedByIllustrator(Boolean value) {
      this.draftApprovedByIllustrator = value;
      return this;
    }

    public Builder draftRejected(Boolean value) {
      this.draftRejected = value;
      return this;
    }

    public Builder finalApprovedByAdmin(Boolean value) {
      this.finalApprovedByAdmin = value;
      return this;
    }

    public Builder finalApprovedByOwner(Boolean value) {
      this.finalApprovedByOwner = value;
      return this;
    }

    public Builder finalRejected(Boolean value) {
      this.finalRejected = value;
      return this;
    }

    public Builder reason(MemeEmojiPackCancelReason value) {
      this.reason = value;
      return this;
    }

    public Builder memeEmojiImageRefs(List<MemeEmojiImageRef> values) {
      this.memeEmojiImageRefs = values;
      return this;
    }

    public Builder tags(List<CatalogTag> values) {
      this.tags = values;
      return this;
    }

    public Builder searchable(Boolean value) {
      this.searchable = value;
      return this;
    }

    public Builder searchBoostScore(Long value) {
      this.searchBoostScore = value;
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

    public Builder requestLimit(Integer value) {
      this.requestLimit = value;
      return this;
    }

    public MemeEmojiPack build() {
      return new MemeEmojiPack(
          id,
          memeId,
          emojiId,
          name,
          description,
          details,
          price,
          fee,
          status,
          previousStatus,
          createdAt,
          updatedAt,
          isDeleted,
          deletedAt,
          ver,
          ownerSub,
          emojiIllustrator,
          draftApprovedByAdmin,
          draftApprovedByIllustrator,
          draftRejected,
          finalApprovedByAdmin,
          finalApprovedByOwner,
          finalRejected,
          reason,
          memeEmojiImageRefs,
          tags,
          searchable,
          searchBoostScore,
          saleStartAt,
          saleEndAt,
          requestLimit
      );
    }
  }
}