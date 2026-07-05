package com.memecommerce.product.port.export.snapshot;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProductSnapshot {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final String status;
  private final String coverImageKey;

  @Builder
  private ProductSnapshot(
      String id,
      String ownerSub,
      String name,
      String description,
      BigDecimal price,
      String status,
      String coverImageKey
  ) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
    this.price = price;
    this.status = status;
    this.coverImageKey = coverImageKey;
  }

  public static ProductSnapshot of(
      String id,
      String ownerSub,
      String name,
      String description,
      BigDecimal price,
      String status,
      String coverImageKey
  ) {
    return ProductSnapshot.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .coverImageKey(coverImageKey)
        .build();
  }
}
