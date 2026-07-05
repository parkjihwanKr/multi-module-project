package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectPromotionRequest {

  private final String sub;
  private final String id;
  private final String cancelReason;

  @Builder
  private RejectPromotionRequest(String sub, String id, String cancelReason) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.cancelReason = cancelReason;
  }

  public static RejectPromotionRequest of(String sub, String id, String cancelReason) {
    return RejectPromotionRequest.builder()
        .sub(sub)
        .id(id)
        .cancelReason(cancelReason)
        .build();
  }
}
