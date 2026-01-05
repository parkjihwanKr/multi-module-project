package com.memecommerce.product.port.snapshot;

import java.math.BigDecimal;
import lombok.Getter;

@Getter
public final class ProductThumbnailSnapshot {

  /**
   * 썸네일(리스트/그리드)에서 사용하는 최소 정보만 담는 View
   */
  private final String id;
  private final String name;
  private final BigDecimal price;
  private final String status;
  private final String coverImageKey;
  private final String ownerNickname;
  private final boolean certVisible;

  public ProductThumbnailSnapshot(
      String id, String name, BigDecimal price,
      String status, String coverImageKey, String ownerNickname, boolean certVisible) {
    this.id = id;
    this.name = name;
    this.price = price;
    this.status = status;
    this.coverImageKey = coverImageKey;
    this.ownerNickname = ownerNickname;
    this.certVisible = certVisible;
  }

  // 선택적으로 빌더를 제공
  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private String id;
    private String name;
    private BigDecimal price;
    private String status;
    private String coverImageKey;
    private String ownerNickname;
    private boolean certVisible;

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder price(BigDecimal price) {
      this.price = price;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public Builder coverImageKey(String coverImageKey) {
      this.coverImageKey = coverImageKey;
      return this;
    }

    public Builder ownerNickname(String ownerNickname) {
      this.ownerNickname = ownerNickname;
      return this;
    }

    public Builder certVisible(boolean certVisible) {
      this.certVisible = certVisible;
      return this;
    }

    public ProductThumbnailSnapshot build() {
      return new ProductThumbnailSnapshot(
          id, name, price, status,
          coverImageKey, ownerNickname, certVisible);
    }
  }
}
