package com.memecommerce.commerce.catalog.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.domain.pricing.TimeSaleDiscount;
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
  private final String ownerNickname;
  private final String ownerEmojiItemKey;
  private final String name;
  private final String description;
  private final CommerceCatalogCategory category;
  private final List<CommerceCatalogColor> color;
  private final List<CommerceCatalogSize> size;
  private final List<String> certificatesToString;
  private final boolean certVisibility;
  private final String thumbnailImageKey;
  private final List<String> imageKeyList;
  // 신규 - 타임세일 할인율
  private final TimeSaleDiscount timeSaleDiscount;
  private final BigDecimal price;
  private final List<CatalogTag> tags;
  private final Long viewCount;
  private final boolean searchable;
  private final Long searchBoostScore;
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
      String ownerNickname,
      String ownerEmojiItemKey,
      String name,
      String description,
      CommerceCatalogCategory category,
      List<CommerceCatalogColor> color,
      List<CommerceCatalogSize> size,
      List<String> certificatesToString,
      boolean certVisibility,
      String thumbnailImageKey,
      List<String> imageKeyList,
      BigDecimal price,
      List<CatalogTag> tags,
      Long viewCount,
      boolean searchable,
      Long searchBoostScore,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      Long ver
  , com.memecommerce.common.domain.pricing.TimeSaleDiscount timeSaleDiscount) {
    this.id = id;
    this.sourceId = sourceId;
    this.sourceType = sourceType;
    this.catalogType = catalogType == null ? CommerceCatalogType.ALL : catalogType;
    this.status = requireStatus(status);
    this.catalogStatus = catalogStatus;
    this.sourceStatus = sourceStatus;
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
    this.ownerEmojiItemKey = ownerEmojiItemKey;
    this.name = name;
    this.description = description;
    this.category = category == null ? CommerceCatalogCategory.ALL : category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.certificatesToString = certificatesToString == null ? List.of() : List.copyOf(certificatesToString);
    this.certVisibility = certVisibility;
    this.thumbnailImageKey = thumbnailImageKey;
    this.imageKeyList = immutableList(imageKeyList);
    this.price = price;
    this.timeSaleDiscount = timeSaleDiscount == null ? com.memecommerce.common.domain.pricing.TimeSaleDiscount.none() : timeSaleDiscount;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.viewCount = viewCount == null ? 0L : viewCount;
    this.searchable = searchable && this.status != CommerceCatalogStatus.POLICY_VIOLATION;
    if (searchBoostScore != null && searchBoostScore < 0) throw new IllegalArgumentException("검색 부스트는 0 이상이어야 합니다.");
    this.searchBoostScore = searchBoostScore == null ? 0L : searchBoostScore;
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

  public String getOwnerNickname() { return ownerNickname; }

  public String getOwnerEmojiItemKey() {
    return ownerEmojiItemKey;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public CommerceCatalogCategory getCategory() { return category; }
  public List<CommerceCatalogColor> getColor() { return color; }
  public List<CommerceCatalogSize> getSize() { return size; }
  public List<String> getCertificatesToString() { return certificatesToString; }
  public boolean isCertVisibility() { return certVisibility; }
  public String getThumbnailImageKey() {
    return thumbnailImageKey;
  }

  public List<String> getImageKeyList() { return imageKeyList; }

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

  public Long getSearchBoostScore() { return searchBoostScore; }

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

  private static <T> List<T> immutableList(List<T> values) {
    return values == null ? List.of() : List.copyOf(values);
  }

  public com.memecommerce.common.domain.pricing.TimeSaleDiscount getTimeSaleDiscount() { return timeSaleDiscount; }
  public com.memecommerce.common.domain.pricing.TimeSaleDiscountRate getDiscountRate() { return timeSaleDiscount.getRate(); }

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
        .ownerNickname(ownerNickname)
        .ownerEmojiItemKey(ownerEmojiItemKey)
        .name(name)
        .description(description)
        .category(category)
        .color(color)
        .size(size)
        .certificatesToString(certificatesToString)
        .certVisibility(certVisibility)
        .thumbnailImageKey(thumbnailImageKey)
        .imageKeyList(imageKeyList)
        .price(price)
        .timeSaleDiscount(timeSaleDiscount)
        .tags(tags)
        .viewCount(viewCount)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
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
    private String ownerNickname;
    private String ownerEmojiItemKey;
    private String name;
    private String description;
    private CommerceCatalogCategory category;
    private List<CommerceCatalogColor> color;
    private List<CommerceCatalogSize> size;
    private List<String> certificatesToString;
    private boolean certVisibility;
    private String thumbnailImageKey;
    private List<String> imageKeyList;
    private com.memecommerce.common.domain.pricing.TimeSaleDiscount timeSaleDiscount;
    private BigDecimal price;
    private List<CatalogTag> tags;
    private Long viewCount;
    private Boolean searchable;
    private Long searchBoostScore;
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

    public Builder ownerNickname(String value) { this.ownerNickname = value; return this; }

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

    public Builder category(CommerceCatalogCategory value) { this.category = value; return this; }
    public Builder category(String value) { this.category = CommerceCatalogCategory.fromCode(value); return this; }
    public Builder color(List<CommerceCatalogColor> value) { this.color = value; return this; }
    public Builder colorCodes(List<String> value) { this.color = value == null ? List.of() : value.stream().map(CommerceCatalogColor::fromCode).toList(); return this; }
    public Builder size(List<CommerceCatalogSize> value) { this.size = value; return this; }
    public Builder sizeCodes(List<String> value) { this.size = value == null ? List.of() : value.stream().map(CommerceCatalogSize::fromCode).toList(); return this; }
    public Builder certificatesToString(List<String> value) { this.certificatesToString = value; return this; }
    public Builder certVisibility(boolean value) { this.certVisibility = value; return this; }
    public Builder thumbnailImageKey(String value) {
      this.thumbnailImageKey = value;
      return this;
    }

    public Builder imageKeyList(List<String> value) { this.imageKeyList = value; return this; }

    public Builder timeSaleDiscount(com.memecommerce.common.domain.pricing.TimeSaleDiscount value) { this.timeSaleDiscount = value; return this; }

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

    public Builder searchBoostScore(Long value) { this.searchBoostScore = value; return this; }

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
          ownerNickname,
          resolvedOwnerEmojiItemKey,
          name,
          description,
          category,
          color,
          size,
          certificatesToString,
          certVisibility,
          thumbnailImageKey,
          imageKeyList,
          price,
          tags,
          viewCount,
          resolvedSearchable,
          searchBoostScore,
          createdAt,
          updatedAt,
          saleStartAt,
          saleEndAt,
          ver, timeSaleDiscount
      );
    }
  }
}
