package com.memecommerce.product.port.snapshot;

import java.math.BigDecimal;
import lombok.Getter;

@Getter
public final class ProductSnapshot {

  private final String id;
  private final String ownerSub;
  private final BigDecimal price;
  private final String status;

  public ProductSnapshot(
      String id, String ownerSub, BigDecimal price, String status) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.price = price;
    this.status = status;
  }

  // 선택적으로 빌더를 제공할 수도 있음
  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private String id;
    private String ownerSub;
    private BigDecimal price;
    private String status;

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder ownerSub(String ownerSub) {
      this.ownerSub = ownerSub;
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

    public ProductSnapshot build() {
      return new ProductSnapshot(id, ownerSub, price, status);
    }
  }
}
