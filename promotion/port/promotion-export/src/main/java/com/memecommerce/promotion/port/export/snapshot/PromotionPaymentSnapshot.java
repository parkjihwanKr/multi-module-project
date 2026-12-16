package com.memecommerce.promotion.port.export.snapshot;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.math.BigDecimal;

/** 프로모션 등록 결제를 준비할 때 필요한 최소 스냅샷이다. */
public record PromotionPaymentSnapshot(
    String promotionId,
    String ownerSub,
    String title,
    String description,
    BigDecimal promotionFee,
    String status) {

  public static PromotionPaymentSnapshot from(Promotion promotion) {
    return new PromotionPaymentSnapshot(
        promotion.getId(),
        promotion.getUserSub(),
        promotion.getTitle(),
        promotion.getDescription(),
        promotion.getPromotionFee(),
        promotion.getStatus() == null ? null : promotion.getStatus().getCode());
  }
}
