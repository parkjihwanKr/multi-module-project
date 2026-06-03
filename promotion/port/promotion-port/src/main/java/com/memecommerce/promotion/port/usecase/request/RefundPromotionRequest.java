package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundPromotionRequest {
  private final String sub;
  private final String id;
  private final PromotionCancelReason cancelReason;
  private final String idempotencyKey;

  @Builder
  private RefundPromotionRequest(
      String sub,
      String id,
      String cancelReason,
      String idempotencyKey) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.cancelReason =
        ValidationAssert.requireNonNull("cancelReason", PromotionCancelReason.from(cancelReason));
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
  }

  public static RefundPromotionRequest of(
      String sub,
      String id,
      String cancelReason,
      String idempotencyKey) {
    return RefundPromotionRequest.builder()
        .sub(sub)
        .id(id)
        .cancelReason(cancelReason)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
