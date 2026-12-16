package com.memecommerce.emoji.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.domain.pricing.TimeSaleDiscount;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class EmojiPack {

  private final String id;
  private final String name;
  private final String description;
  private final EmojiPackStatus status;
  private final EmojiPackStatus previousStatus;
  private final List<CatalogTag> tags;
  private final TimeSaleDiscount timeSaleDiscount;
  private final BigDecimal price;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String ownerSub;
  private final String ownerNickname;
  private final String primaryImageKey;
  private final List<EmojiImageRef> emojiImageRefs;
  private final boolean isDerivative;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final EmojiPackCommissionRejectReason commissionRejectReason;
  private final EmojiPackRefundReason refundReason;

  private EmojiPack(
      String id,
      String name,
      String description,
      EmojiPackStatus status,
      EmojiPackStatus previousStatus,
      List<CatalogTag> tags,
      BigDecimal price,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      boolean isDeleted,
      Instant deletedAt,
      Long ver,
      String ownerSub,
      String ownerNickname,
      String primaryImageKey,
      List<EmojiImageRef> emojiImageRefs,
      boolean isDerivative,
      boolean searchable,
      Long searchBoostScore,
      EmojiPackCommissionRejectReason commissionRejectReason,
      EmojiPackRefundReason refundReason,
      TimeSaleDiscount timeSaleDiscount) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.status = status;
    this.previousStatus = previousStatus;
    this.tags = immutableList(tags);
    this.price = price;
    this.timeSaleDiscount = timeSaleDiscount == null ? TimeSaleDiscount.none() : timeSaleDiscount;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.isDeleted = isDeleted;
    this.deletedAt = deletedAt;
    this.ver = ver;
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
    this.primaryImageKey = primaryImageKey;
    this.emojiImageRefs = immutableList(emojiImageRefs);
    this.isDerivative = isDerivative;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.commissionRejectReason = commissionRejectReason;
    this.refundReason = refundReason;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public EmojiPackStatus getStatus() {
    return status;
  }

  public EmojiPackStatus getPreviousStatus() {
    return previousStatus;
  }

  public List<CatalogTag> getTags() {
    return tags;
  }

  public BigDecimal getPrice() {
    return price;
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

  public boolean getIsDeleted() {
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

  public String getOwnerNickname() {
    return ownerNickname;
  }

  public String getPrimaryImageKey() {
    return primaryImageKey;
  }

  public List<EmojiImageRef> getEmojiImageRefs() {
    return emojiImageRefs;
  }

  public boolean isDerivative() {
    return isDerivative;
  }

  public boolean isSearchable() {
    return searchable;
  }

  public Long getSearchBoostScore() {
    return searchBoostScore;
  }

  public EmojiPackCommissionRejectReason getCommissionRejectReason() {
    return commissionRejectReason;
  }

  public EmojiPackRefundReason getRefundReason() {
    return refundReason;
  }

  public com.memecommerce.common.domain.pricing.TimeSaleDiscount getTimeSaleDiscount() { return timeSaleDiscount; }
  public com.memecommerce.common.domain.pricing.TimeSaleDiscountRate getDiscountRate() { return timeSaleDiscount.getRate(); }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .name(name)
        .description(description)
        .status(status)
        .previousStatus(previousStatus)
        .tags(tags)
        .price(price)
        .timeSaleDiscount(timeSaleDiscount)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .primaryImageKey(primaryImageKey)
        .emojiImageRefs(emojiImageRefs)
        .isDerivative(isDerivative)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .commissionRejectReason(commissionRejectReason)
        .refundReason(refundReason);
  }

  private static <T> List<T> immutableList(List<T> values) {
    return values == null ? List.of() : List.copyOf(values);
  }

  public static final class Builder {

    private String id;
    private String name;
    private String description;
    private EmojiPackStatus status;
    private EmojiPackStatus previousStatus;
    private List<CatalogTag> tags;
    private TimeSaleDiscount timeSaleDiscount;
    private BigDecimal price;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant saleStartAt;
    private Instant saleEndAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String ownerSub;
    private String ownerNickname;
    private String primaryImageKey;
    private List<EmojiImageRef> emojiImageRefs;
    private boolean isDerivative;
    private boolean searchable;
    private Long searchBoostScore;
    private EmojiPackCommissionRejectReason commissionRejectReason;
    private EmojiPackRefundReason refundReason;

    private Builder() {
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

    public Builder timeSaleDiscount(TimeSaleDiscount value) { this.timeSaleDiscount = value; return this; }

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

    public Builder ownerNickname(String value) {
      this.ownerNickname = value;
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

    public Builder commissionRejectReason(EmojiPackCommissionRejectReason value) {
      this.commissionRejectReason = value;
      return this;
    }

    public Builder refundReason(EmojiPackRefundReason value) {
      this.refundReason = value;
      return this;
    }

    public EmojiPack build() {
      return new EmojiPack(
          id,
          name,
          description,
          status,
          previousStatus,
          tags,
          price,
          createdAt,
          updatedAt,
          saleStartAt,
          saleEndAt,
          isDeleted,
          deletedAt,
          ver,
          ownerSub,
          ownerNickname,
          primaryImageKey,
          emojiImageRefs,
          isDerivative,
          searchable,
          searchBoostScore,
          commissionRejectReason,
          refundReason,
          timeSaleDiscount
      );
    }
  }
}
