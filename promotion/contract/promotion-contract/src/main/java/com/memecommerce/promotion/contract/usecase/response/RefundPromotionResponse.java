package com.memecommerce.promotion.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundPromotionResponse {
  private final String id;
  private final String targetType;
  private final String targetId;
  private final String userSub;
  private final String status;
  private final String previousStatus;
  private final String cancelReason;
  private final String refundIdempotencyKey;
  private final Long refundAmount;

  @Builder
  private RefundPromotionResponse(String id, String targetType, String targetId, String userSub,
      String status, String previousStatus, String cancelReason, String refundIdempotencyKey,
      Long refundAmount) {

    this.id = id;
    this.targetType = targetType;
    this.targetId = targetId;
    this.userSub = userSub;
    this.status = status;
    this.previousStatus = previousStatus;
    this.cancelReason = cancelReason;
    this.refundIdempotencyKey = refundIdempotencyKey;
    this.refundAmount = refundAmount;
  }

  public static RefundPromotionResponse of(
      String id, String targetType, String targetId, String userSub,
      String status, String previousStatus, String cancelReason,
      String refundIdempotencyKey, Long refundAmount) {
    return RefundPromotionResponse.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .userSub(userSub)
        .status(status)
        .previousStatus(previousStatus)
        .cancelReason(cancelReason)
        .refundIdempotencyKey(refundIdempotencyKey)
        .refundAmount(refundAmount)
        .build();
  }
}
