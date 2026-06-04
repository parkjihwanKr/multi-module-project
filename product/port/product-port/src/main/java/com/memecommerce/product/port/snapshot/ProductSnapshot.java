package com.memecommerce.product.port.snapshot;

import com.memecommerce.product.domain.entity.Product;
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
  private final long viewCount;

  @Builder
  private ProductSnapshot(
      String id, String ownerSub, String name,
      String description, BigDecimal price, String status, String coverImageKey, long viewCount) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
    this.price = price;
    this.status = status;
    this.coverImageKey = coverImageKey;
    this.viewCount = viewCount;
  }

  public static ProductSnapshot from(Product product){
    return ProductSnapshot.builder()
        .id(product.getId())
        .ownerSub(product.getUserSub())
        .name(product.getName())
        .description(product.getDescription())
        .status(product.getStatus().getCode())
        .price(product.getPrice())
        .coverImageKey(product.getCoverImageKey())
        .viewCount(product.getViewCount() == null ? 0L : product.getViewCount())
        .build();
  }
}
