package com.memecommerce.commerce.catalog.port.export.usecase.snapshot;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CommerceCatalogSnapshot {
  private final String targetId;
  private final String targetType;
  private final BigDecimal price;
  private final String name;
  private final String description;
  private final String thumbnailImageKey;
  private final String ownerSub;

  @Builder
  public CommerceCatalogSnapshot(
      String targetId,
      String targetType,
      BigDecimal price,
      String name,
      String description,
      String thumbnailImageKey,
      String ownerSub) {
    this.targetId = targetId;
    this.targetType = targetType;
    this.price = price;
    this.name = name;
    this.description = description;
    this.thumbnailImageKey = thumbnailImageKey;
    this.ownerSub = ownerSub;
  }

  public static CommerceCatalogSnapshot from(CommerceCatalog catalog) {
    return CommerceCatalogSnapshot.builder()
        .targetId(catalog.getSourceId())
        .targetType(catalog.getSourceType().getCode())
        .price(catalog.getPrice())
        .name(catalog.getName())
        .description(catalog.getDescription())
        .thumbnailImageKey(catalog.getThumbnailImageKey())
        .ownerSub(catalog.getOwnerSub())
        .build();
  }
}
