package com.memecommerce.commerce.catalog.port.export.usecase.snapshot;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import java.math.BigDecimal;
import java.time.Instant;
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
  private final String status;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  @Builder
  public CommerceCatalogSnapshot(
      String targetId,
      String targetType,
      BigDecimal price,
      String name,
      String description,
      String thumbnailImageKey,
      String ownerSub, String status, Instant saleStartAt, Instant saleEndAt) {
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.status = status;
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
        .targetType(catalog.getSourceType() == com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType.MEME_EMOJI
            && catalog.getStatus() == com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus.REGISTRATION_PENDING
            ? "MEME_EMOJI_REGISTRATION" : catalog.getSourceType().getCode())
        .price(catalog.getPrice())
        .name(catalog.getName())
        .description(catalog.getDescription())
        .thumbnailImageKey(catalog.getThumbnailImageKey())
        .ownerSub(catalog.getOwnerSub())
        .status(catalog.getStatus().getCode())
        .saleStartAt(catalog.getSaleStartAt())
        .saleEndAt(catalog.getSaleEndAt())
        .build();
  }
}
