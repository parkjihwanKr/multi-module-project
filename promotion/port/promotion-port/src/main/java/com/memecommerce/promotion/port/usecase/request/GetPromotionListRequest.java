package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionListRequest {
  public static final int DEFAULT_SIZE = 10;
  public static final int MAX_SIZE = 10;

  private final int size;
  private final String productId;
  private final String type;
  private final PromotionStatus status;
  private final Instant displayAt;

  @Builder
  private GetPromotionListRequest(
      Integer size,
      String productId,
      String type,
      PromotionStatus status,
      Instant displayAt
  ) {
    int requestedSize = size == null || size <= 0 ? DEFAULT_SIZE : size;
    this.size = Math.min(requestedSize, MAX_SIZE);
    this.productId = ValidationAssert.trimToNull(productId);
    this.type = ValidationAssert.trimToNull(type);
    this.status = status == null ? PromotionStatus.IN_PROGRESS : status;
    this.displayAt = displayAt == null ? Instant.now() : displayAt;
  }

  public static GetPromotionListRequest of(
      Integer size,
      String productId,
      String type,
      String status,
      Instant displayAt
  ) {
    return GetPromotionListRequest.builder()
        .size(size)
        .productId(productId)
        .type(type)
        .status(status == null || status.isBlank() ? PromotionStatus.IN_PROGRESS : PromotionStatus.from(status))
        .displayAt(displayAt)
        .build();
  }
}
