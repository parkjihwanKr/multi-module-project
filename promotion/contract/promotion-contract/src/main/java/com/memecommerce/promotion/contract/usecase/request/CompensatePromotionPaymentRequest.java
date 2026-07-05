package com.memecommerce.promotion.contract.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CompensatePromotionPaymentRequest {

  private final String promotionId;
  private final String targetType;
  private final String targetId;
  private final String userSub;

  private final String paymentKey;
  private final String idempotencyKey;
  private final String currency;

  private final String provider;
  private final String providerPaymentKey;
  private final String providerStatus;
  private final Long amount;
  private final String failureReason;

  @Builder
  private CompensatePromotionPaymentRequest(
      String promotionId,
      String targetType,
      String targetId,
      String userSub,
      String paymentKey,
      String idempotencyKey,
      String currency,
      String provider,
      String providerPaymentKey,
      String providerStatus,
      Long amount,
      String failureReason
  ) {
    this.promotionId = promotionId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.userSub = userSub;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.currency = currency;
    this.provider = provider;
    this.providerPaymentKey = providerPaymentKey;
    this.providerStatus = providerStatus;
    this.amount = amount;
    this.failureReason = failureReason;
  }
}
