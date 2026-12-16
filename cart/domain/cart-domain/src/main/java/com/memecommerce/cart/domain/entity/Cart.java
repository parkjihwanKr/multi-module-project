package com.memecommerce.cart.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

public final class Cart {

  private final String id;
  private final String userSub;
  private final CartItemType itemType;
  private final String itemId;
  private final String title;
  private final String thumbnailImageKey;
  private final BigDecimal unitPrice;
  private final boolean selected;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;
  private final CartStatus status;
  private final String checkoutOrderId;

  private Cart(Builder builder) {
    this.id = builder.id;
    this.userSub = builder.userSub;
    this.itemType = builder.itemType;
    this.itemId = builder.itemId;
    this.title = builder.title;
    this.thumbnailImageKey = builder.thumbnailImageKey;
    this.unitPrice = builder.unitPrice;
    this.selected = builder.selected;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
    this.ver = builder.ver;
    this.status = builder.status == null ? CartStatus.ACTIVE : builder.status;
    this.checkoutOrderId = builder.checkoutOrderId;
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getId() {
    return id;
  }

  public String getUserSub() {
    return userSub;
  }

  public CartItemType getItemType() {
    return itemType;
  }

  public String getItemId() {
    return itemId;
  }

  public String getTitle() {
    return title;
  }

  public String getThumbnailImageKey() {
    return thumbnailImageKey;
  }


  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public boolean isSelected() {
    return selected;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getVer() {
    return ver;
  }
  public CartStatus getStatus() { return status; }
  public String getCheckoutOrderId() { return checkoutOrderId; }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .userSub(userSub)
        .itemType(itemType)
        .itemId(itemId)
        .title(title)
        .thumbnailImageKey(thumbnailImageKey)
        .unitPrice(unitPrice)
        .selected(selected)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .status(status)
        .checkoutOrderId(checkoutOrderId);
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private CartItemType itemType;
    private String itemId;
    private String title;
    private String thumbnailImageKey;
    private BigDecimal unitPrice;
    private boolean selected;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;
    private CartStatus status = CartStatus.ACTIVE;
    private String checkoutOrderId;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder userSub(String userSub) {
      this.userSub = userSub;
      return this;
    }

    public Builder itemType(CartItemType itemType) {
      this.itemType = itemType;
      return this;
    }

    public Builder itemId(String itemId) {
      this.itemId = itemId;
      return this;
    }

    public Builder title(String title) {
      this.title = title;
      return this;
    }

    public Builder thumbnailImageKey(String thumbnailImageKey) {
      this.thumbnailImageKey = thumbnailImageKey;
      return this;
    }


    public Builder unitPrice(BigDecimal unitPrice) {
      this.unitPrice = unitPrice;
      return this;
    }

    public Builder selected(boolean selected) {
      this.selected = selected;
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

    public Builder ver(Long ver) {
      this.ver = ver;
      return this;
    }
    public Builder status(CartStatus status) { this.status = status; return this; }
    public Builder checkoutOrderId(String checkoutOrderId) { this.checkoutOrderId = checkoutOrderId; return this; }

    public Cart build() {
      return new Cart(this);
    }
  }
}
