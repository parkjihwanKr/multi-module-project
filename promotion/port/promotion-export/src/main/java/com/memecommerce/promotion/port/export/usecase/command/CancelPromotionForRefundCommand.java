package com.memecommerce.promotion.port.export.usecase.command;

/** 주문 환불에 따라 프로모션을 취소하는 외부 BC 명령이다. */
public record CancelPromotionForRefundCommand(String promotionId) {

  public CancelPromotionForRefundCommand {
    if (promotionId == null || promotionId.isBlank()) {
      throw new IllegalArgumentException("promotionId must not be blank");
    }
  }

  public static CancelPromotionForRefundCommand of(String promotionId) {
    return new CancelPromotionForRefundCommand(promotionId);
  }
}
