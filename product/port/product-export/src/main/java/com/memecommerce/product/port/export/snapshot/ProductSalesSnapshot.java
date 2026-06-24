package com.memecommerce.product.port.export.snapshot;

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

  public static ProductSalesSnapshot of(
      String id,
      String ownerSub,
      String name,
      String description,
      BigDecimal price,
      String status,
      Instant saleStartAt,
      Instant saleEndAt
  ) {
    return ProductSalesSnapshot.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .build();
  }
}