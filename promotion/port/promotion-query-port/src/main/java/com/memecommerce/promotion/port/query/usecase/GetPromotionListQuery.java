package com.memecommerce.promotion.port.query.usecase;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionListQuery {
  private final int size;
  private final String productId;
  private final String type;
  private final PromotionStatus status;
  private final Instant displayAt;

  @Builder
  private GetPromotionListQuery(
      int size,
      String productId,
      String type,
      PromotionStatus status,
      Instant displayAt
  ) {
    this.size = size;
    this.productId = productId;
    this.type = type;
    this.status = status;
    this.displayAt = displayAt;
  }

  public static GetPromotionListQuery of(
      int size,
      String productId,
      String type,
      PromotionStatus status,
      Instant displayAt) {
    return GetPromotionListQuery.builder()
        .size(size)
        .productId(productId)
        .type(type)
        .status(status)
        .displayAt(displayAt)
        .build();
  }
}