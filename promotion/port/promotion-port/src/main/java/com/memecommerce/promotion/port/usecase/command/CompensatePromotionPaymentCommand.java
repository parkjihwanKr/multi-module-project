package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CompensatePromotionPaymentCommand {

  private final String promotionId;
  private final String productId;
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
  private CompensatePromotionPaymentCommand(
      String promotionId,
      String productId,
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
    this.productId = productId;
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

  public static CompensatePromotionPaymentCommand from(
      Promotion promotion,
      ConfirmPromotionPaymentRequest request,
      String provider, String providerPaymentKey,
      String providerStatus, Long amount, Throwable failure) {
    return CompensatePromotionPaymentCommand.builder()
        .promotionId(promotion.getId())
        .productId(promotion.getProductId())
        .userSub(promotion.getUserSub())
        .paymentKey(request.getPaymentKey())
        .idempotencyKey(request.getIdempotencyKey())
        .currency(request.getCurrency())
        .provider(provider)
        .providerPaymentKey(providerPaymentKey)
        .providerStatus(providerStatus)
        .amount(amount)
        .failureReason(failure.getMessage())
        .build();
  }
}