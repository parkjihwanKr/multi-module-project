package com.memecommerce.promotion.port.usecase.query;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.port.usecase.request.GetPromotionListRequest;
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
  ){
    this.size = size;
    this.productId = productId;
    this.type = type;
    this.status = status;
    this.displayAt = displayAt;
  }

  public static GetPromotionListQuery from(GetPromotionListRequest request){
    return GetPromotionListQuery.builder()
        .size(request.getSize())
        .productId(request.getProductId())
        .type(request.getType())
        .status(request.getStatus())
        .displayAt(request.getDisplayAt())
        .build();
  }
}
