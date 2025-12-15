package com.memecommerce.product.port.view;

import java.math.BigDecimal;
import lombok.Getter;

@Getter
public final class ProductSnapshotView {

  private final String id;
  private final String ownerNickname;
  private final BigDecimal price;
  private final Long quantity;
  private final String status;

  public ProductSnapshotView(
      String id, String ownerNickname, BigDecimal price,
      Long quantity, String status) {
    this.id = id;
    this.ownerNickname = ownerNickname;
    this.price = price;
    this.quantity = quantity;
    this.status = status;
  }

  // 선택적으로 빌더를 제공할 수도 있음
  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private String id;
    private String ownerNickname;
    private BigDecimal price;
    private Long quantity;
    private String status;

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder ownerNickname(String ownerNickname) {
      this.ownerNickname = ownerNickname;
      return this;
    }

    public Builder price(BigDecimal price) {
      this.price = price;
      return this;
    }

    public Builder quantity(Long quantity) {
      this.quantity = quantity;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public ProductSnapshotView build() {
      return new ProductSnapshotView(
          id, ownerNickname, price, quantity, status);
    }
  }
}
