package com.memecommerce.inventory.domain.entity;

import java.time.Instant;

public final class Inventory {

  private final String productId;
  private final Long availableQty;
  private final Long reservedQty;
  private final Long totalQty;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private Inventory(
      String productId,
      Long availableQty,
      Long reservedQty,
      Long totalQty,
      Instant createdAt,
      Instant updatedAt,
      Long ver
  ) {
    this.productId = productId;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  public String getInventoryId() { return productId; }
  public String getBaseProductId() { return productId == null ? null : productId.split("#", -1)[0]; }
  public String getTargetItemColor() {
    String[] parts = productId == null ? new String[0] : productId.split("#", -1);
    return parts.length == 3 ? parts[1] : null;
  }
  public String getTargetItemSize() {
    String[] parts = productId == null ? new String[0] : productId.split("#", -1);
    return parts.length == 3 ? parts[2] : null;
  }

  public String getProductId() {
    return productId;
  }

  public Long getAvailableQty() {
    return availableQty;
  }

  public Long getReservedQty() {
    return reservedQty;
  }

  public Long getTotalQty() {
    return totalQty;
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

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static final class Builder {

    private String productId;
    private Long availableQty;
    private Long reservedQty;
    private Long totalQty;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    private Builder() {
    }

    public Builder productId(String value) {
      this.productId = value;
      return this;
    }

    public Builder availableQty(Long value) {
      this.availableQty = value;
      return this;
    }

    public Builder reservedQty(Long value) {
      this.reservedQty = value;
      return this;
    }

    public Builder totalQty(Long value) {
      this.totalQty = value;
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

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public Inventory build() {
      return new Inventory(
          productId,
          availableQty,
          reservedQty,
          totalQty,
          createdAt,
          updatedAt,
          ver
      );
    }
  }
}
