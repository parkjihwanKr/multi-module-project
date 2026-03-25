package com.memecommerce.product.port.snapshot;

import com.memecommerce.product.domain.entity.Product;
import java.math.BigDecimal;
import lombok.Getter;

@Getter
public final class ProductSnapshot {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final String status;

  public ProductSnapshot(
      String id, String ownerSub, String name,
      String description, BigDecimal price, String status) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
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
    private String name;
    private String description;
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

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder description(String description) {
      this.description = description;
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
      return new ProductSnapshot(id, ownerSub, name, description, price, status);
    }
  }

  public static ProductSnapshot from(Product product){
    return ProductSnapshot.builder()
        .id(product.getId())
        .ownerSub(product.getUserSub())
        .name(product.getName())
        .description(product.getDescription())
        .status(product.getStatus().getCode())
        .price(product.getPrice())
        .build();
  }
}
