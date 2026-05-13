package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApplyPromotionResponse {

  private final String id;
  private final String status;
  private final String startAt;
  private final String endAt;

  @Builder
  private ApplyPromotionResponse(String id, String status, String startAt, String endAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.startAt = ValidationAssert.requireNonBlank("startAt", startAt);
    this.endAt = ValidationAssert.requireNonBlank("endAt", endAt);
  }

  public static ApplyPromotionResponse of(
      String id, PromotionStatus status, Instant startAt, Instant endAt) {
    return ApplyPromotionResponse.builder()
        .id(id)
        .status(PromotionResponseSupport.statusCode(status))
        .startAt(PromotionResponseSupport.isoInstant(startAt))
        .endAt(PromotionResponseSupport.isoInstant(endAt))
        .build();
  }
}
