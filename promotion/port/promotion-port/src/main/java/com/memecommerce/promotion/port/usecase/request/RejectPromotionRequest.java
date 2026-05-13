package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectPromotionRequest {

  private final String sub;
  private final String id;
  private final PromotionCancelReason cancelReason;

  @Builder
  private RejectPromotionRequest(
      String sub,
      String id,
      PromotionCancelReason cancelReason
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.cancelReason = ValidationAssert.requireNonNull("cancelReason", cancelReason);
  }

  public static RejectPromotionRequest of(
      String sub,
      String id,
      PromotionCancelReason cancelReason
  ) {
    return RejectPromotionRequest.builder()
        .sub(sub)
        .id(id)
        .cancelReason(cancelReason)
        .build();
  }
}
