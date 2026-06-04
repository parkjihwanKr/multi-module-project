package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.Promotion;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundPromotionResponse {
  private final String id;
  private final String productId;
  private final String targetType;
  private final String targetId;
  private final String userSub;
  private final String status;
  private final String previousStatus;
  private final String cancelReason;
  private final String refundIdempotencyKey;
  private final Long refundAmount;

  public static RefundPromotionResponse of(
      Promotion promotion,
      String refundIdempotencyKey,
      Long refundAmount) {
    return RefundPromotionResponse.builder()
        .id(promotion.getId())
        .productId(promotion.getProductId())
        .targetType(promotion.getTargetType().getCode())
        .targetId(promotion.getTargetId())
        .userSub(promotion.getUserSub())
        .status(PromotionResponseSupport.statusCode(promotion.getStatus()))
        .previousStatus(PromotionResponseSupport.statusCode(promotion.getPreviousStatus()))
        .cancelReason(PromotionResponseSupport.cancelReasonCode(promotion.getCancelReason()))
        .refundIdempotencyKey(refundIdempotencyKey)
        .refundAmount(refundAmount)
        .build();
  }
}
