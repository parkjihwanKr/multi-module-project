package com.memecommerce.product.port.snapshot;

import com.memecommerce.product.domain.entity.Product;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProductSalesSnapshot {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final String status;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  @Builder
  private ProductSalesSnapshot(
      String id,
      String ownerSub,
      String name,
      String description,
      BigDecimal price,
      String status,
      Instant saleStartAt,
      Instant saleEndAt
  ) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
    this.price = price;
    this.status = status;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
  }

  public static ProductSalesSnapshot from(Product product) {
    return ProductSalesSnapshot.builder()
        .id(product.getId())
        .ownerSub(product.getUserSub())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .status(product.getStatus().getCode())
        .saleStartAt(product.getSaleStartAt())
        .saleEndAt(product.getSaleEndAt())
        .build();
  }
}
