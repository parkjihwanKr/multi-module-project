package com.memecommerce.product.port.export.snapshot;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProductThumbnailSnapshot {

  /**
   * 썸네일(리스트/그리드)에서 사용하는 최소 정보만 담는 Snapshot
   */
  private final String id;
  private final String name;
  private final BigDecimal price;
  private final String status;
  private final String coverImageKey;
  private final String ownerNickname;
  private final boolean certVisible;

  @Builder
  private ProductThumbnailSnapshot(
      String id,
      String name,
      BigDecimal price,
      String status,
      String coverImageKey,
      String ownerNickname,
      boolean certVisible
  ) {
    this.id = id;
    this.name = name;
    this.price = price;
    this.status = status;
    this.coverImageKey = coverImageKey;
    this.ownerNickname = ownerNickname;
    this.certVisible = certVisible;
  }

  public static ProductThumbnailSnapshot of(
      String id,
      String name,
      BigDecimal price,
      String status,
      String coverImageKey,
      String ownerNickname,
      boolean certVisible
  ) {
    return ProductThumbnailSnapshot.builder()
        .id(id)
        .name(name)
        .price(price)
        .status(status)
        .coverImageKey(coverImageKey)
        .ownerNickname(ownerNickname)
        .certVisible(certVisible)
        .build();
  }
}