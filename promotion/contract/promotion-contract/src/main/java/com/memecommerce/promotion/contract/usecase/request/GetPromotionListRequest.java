package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionListRequest {
  public static final int DEFAULT_SIZE = 10;
  public static final int MAX_SIZE = 10;

  private final int size;
  private final String type;
  private final String status;
  private final Instant displayAt;

  @Builder
  private GetPromotionListRequest(
      Integer size,
      String type,
      String status,
      Instant displayAt
  ) {
    int requestedSize = size == null || size <= 0 ? DEFAULT_SIZE : size;
    this.size = Math.min(requestedSize, MAX_SIZE);
    this.type = ValidationAssert.trimToNull(type);
    this.status = status == null ? "IN_PROGRESS" : status;
    this.displayAt = displayAt == null ? Instant.now() : displayAt;
  }

  public static GetPromotionListRequest of(
      Integer size,
      String type,
      String status,
      Instant displayAt
  ) {
    return GetPromotionListRequest.builder()
        .size(size)
        .type(type)
        .status(status == null || status.isBlank() ? "IN_PROGRESS" : status)
        .displayAt(displayAt)
        .build();
  }
}
