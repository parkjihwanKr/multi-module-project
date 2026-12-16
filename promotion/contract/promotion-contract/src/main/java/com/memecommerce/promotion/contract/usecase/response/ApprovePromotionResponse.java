package com.memecommerce.promotion.contract.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApprovePromotionResponse {

  private final String id;
  private final String status;
  private final String startAt;
  private final String endAt;

  @Builder
  private ApprovePromotionResponse(String id, String status, String startAt, String endAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.startAt = ValidationAssert.requireNonBlank("startAt", startAt);
    this.endAt = ValidationAssert.requireNonBlank("endAt", endAt);
  }

  public static ApprovePromotionResponse of(
      String id, String status, Instant startAt, Instant endAt) {
    return ApprovePromotionResponse.builder()
        .id(id)
        .status(status)
        .startAt(PromotionResponseSupport.isoInstant(startAt))
        .endAt(PromotionResponseSupport.isoInstant(endAt))
        .build();
  }
}
