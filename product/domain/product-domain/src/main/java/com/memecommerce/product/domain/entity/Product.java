package com.memecommerce.product.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Product {

  private final List<String> inventoryIds;
  private final String id;
  private final String userSub;
  private final String name;
  private final String description;

  private final com.memecommerce.common.domain.pricing.TimeSaleDiscount timeSaleDiscount;
  private final BigDecimal price;
  private final ProductCategory category;
  private final List<ProductColor> color;
  private final List<ProductSize> size;
  private final List<CatalogTag> tags;

  private final ProductStatus status;
  private final ProductStatus previousStatus;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  private final boolean certVisibility;

  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;

  private final String statusCreatedAt;
  private final Long ver;
  private final String ownerNickname;

  private Product(Builder builder) {
    this.inventoryIds =
        builder.inventoryIds == null ? List.of() : List.copyOf(builder.inventoryIds);
    this.id = builder.id;
    this.userSub = builder.userSub;
    this.name = builder.name;
    this.description = builder.description;
    this.price = builder.price;
    this.timeSaleDiscount = builder.timeSaleDiscount == null ? com.memecommerce.common.domain.pricing.TimeSaleDiscount.none() : builder.timeSaleDiscount;
    this.category = builder.category;
    this.color = builder.color == null ? List.of() : List.copyOf(builder.color);
    this.size = builder.size == null ? List.of() : List.copyOf(builder.size);
    this.tags = builder.tags;
    this.status = builder.status;
    this.previousStatus = builder.previousStatus;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
    this.saleStartAt = builder.saleStartAt;
    this.saleEndAt = builder.saleEndAt;
    this.certVisibility = builder.certVisibility;
    this.coverImageKey = builder.coverImageKey;
    this.thumbnailProductImageKey = builder.thumbnailProductImageKey;
    this.imageKeyList = builder.imageKeyList;
    this.certificateKeyList = builder.certificateKeyList;
    this.statusCreatedAt =
        builder.statusCreatedAt != null
            ? builder.statusCreatedAt
            : buildStatusCreatedAt(builder.status, builder.createdAt);
    this.ver = builder.ver;
    this.ownerNickname = builder.ownerNickname;
  }

  private static String buildStatusCreatedAt(ProductStatus status, Instant createdAt) {
    if (status == null || createdAt == null) {
      return null;
    }

    return status.getCode() + "#" + createdAt.toEpochMilli();
  }

  public com.memecommerce.common.domain.pricing.TimeSaleDiscount getTimeSaleDiscount() { return timeSaleDiscount; }
  public com.memecommerce.common.domain.pricing.TimeSaleDiscountRate getDiscountRate() { return timeSaleDiscount.getRate(); }

  public static Builder builder() {
    return new Builder();
  }

  public List<String> getInventoryIds() {
    return inventoryIds;
  }

  public String getId() {
    return id;
  }

  public String getUserSub() {
    return userSub;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public ProductCategory getCategory() {
    return category;
  }

  public List<ProductColor> getColor() {
    return color;
  }

  public List<ProductSize> getSize() {
    return size;
  }

  public List<CatalogTag> getTags() {
    return tags;
  }



  public ProductStatus getStatus() {
    return status;
  }

  public ProductStatus getPreviousStatus() {
    return previousStatus;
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

  public boolean isCertVisibility() {
    return certVisibility;
  }

  public String getCoverImageKey() {
    return coverImageKey;
  }

  public String getThumbnailProductImageKey() {
    return thumbnailProductImageKey;
  }

  public List<String> getImageKeyList() {
    return imageKeyList;
  }

  public List<String> getCertificateKeyList() {
    return certificateKeyList;
  }

  public String getStatusCreatedAt() {
    return statusCreatedAt;
  }

  public Long getVer() {
    return ver;
  }

  public String getOwnerNickname() {
    return ownerNickname;
  }

  public static final class Builder {
    private List<String> inventoryIds;

    public Builder inventoryIds(List<String> value) {
      this.inventoryIds = value;
      return this;
    }

    private String id;
    private String userSub;
    private String name;
    private String description;

    private com.memecommerce.common.domain.pricing.TimeSaleDiscount timeSaleDiscount;
    private BigDecimal price;
    private ProductCategory category;
    private List<ProductColor> color;
    private List<ProductSize> size;
    private List<CatalogTag> tags;

    private ProductStatus status;
    private ProductStatus previousStatus;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant saleStartAt;
    private Instant saleEndAt;

    private boolean certVisibility;

    private String coverImageKey;
    private String thumbnailProductImageKey;
    private List<String> imageKeyList;
    private List<String> certificateKeyList;

    private String statusCreatedAt;
    private Long ver;
    private String ownerNickname;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder userSub(String userSub) {
      this.userSub = userSub;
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

    public Builder timeSaleDiscount(com.memecommerce.common.domain.pricing.TimeSaleDiscount value) { this.timeSaleDiscount = value; return this; }

    public Builder price(BigDecimal price) {
      this.price = price;
      return this;
    }

    public Builder category(ProductCategory category) {
      this.category = category;
      return this;
    }

    public Builder categories(ProductCategory category) {
      this.category = category;
      return this;
    }

    public Builder color(List<ProductColor> color) {
      this.color = color == null ? List.of() : List.copyOf(color);
      return this;
    }

    public Builder size(List<ProductSize> size) {
      this.size = size == null ? List.of() : List.copyOf(size);
      return this;
    }

    public Builder tags(List<CatalogTag> tags) {
      this.tags = tags;
      return this;
    }



    public Builder status(ProductStatus status) {
      this.status = status;
      return this;
    }

    public Builder previousStatus(ProductStatus previousStatus) {
      this.previousStatus = previousStatus;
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

    public Builder certVisibility(boolean certVisibility) {
      this.certVisibility = certVisibility;
      return this;
    }

    public Builder coverImageKey(String coverImageKey) {
      this.coverImageKey = coverImageKey;
      return this;
    }

    public Builder thumbnailProductImageKey(String thumbnailProductImageKey) {
      this.thumbnailProductImageKey = thumbnailProductImageKey;
      return this;
    }

    public Builder imageKeyList(List<String> imageKeyList) {
      this.imageKeyList = imageKeyList;
      return this;
    }

    public Builder certificateKeyList(List<String> certificateKeyList) {
      this.certificateKeyList = certificateKeyList;
      return this;
    }

    public Builder statusCreatedAt(String statusCreatedAt) {
      this.statusCreatedAt = statusCreatedAt;
      return this;
    }

    public Builder ver(Long ver) {
      this.ver = ver;
      return this;
    }

    public Builder ownerNickname(String ownerNickname) {
      this.ownerNickname = ownerNickname;
      return this;
    }

    public Product build() {
      return new Product(this);
    }
  }
}
