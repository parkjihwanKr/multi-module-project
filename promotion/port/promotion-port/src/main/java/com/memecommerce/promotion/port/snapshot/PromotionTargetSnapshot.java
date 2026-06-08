package com.memecommerce.promotion.port.snapshot;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import java.time.Instant;
import lombok.Getter;

@Getter
public final class PromotionTargetSnapshot {
  private final PromotionTargetType type;
  private final String id;
  private final String ownerSub;
  private final String name;
  private final Long viewCount;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  private PromotionTargetSnapshot(
      PromotionTargetType type,
      String id,
      String ownerSub,
      String name,
      Long viewCount,
      Instant saleStartAt,
      Instant saleEndAt) {
    this.type = ValidationAssert.requireNonNull("type", type);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.viewCount = viewCount;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
  }

  public static PromotionTargetSnapshot of(
      PromotionTargetType type,
      String id,
      String ownerSub,
      String name,
      Long viewCount,
      Instant saleStartAt,
      Instant saleEndAt) {
    return new PromotionTargetSnapshot(
        type, id, ownerSub, name, viewCount, saleStartAt, saleEndAt);
  }

  public long requireViewCount() {
    if (viewCount == null) {
      throw new IllegalStateException(type.getCode() + " 대상의 viewCount 집계 계약이 필요합니다.");
    }
    return viewCount;
  }
}
