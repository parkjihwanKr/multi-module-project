package com.memecommerce.emoji.port.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundEmojiPackResponse {

  private final String id;
  private final String status;
  private final String provider;
  private final String providerStatus;
  private final Long amount;
  private final String paymentKey;

  @Builder
  private RefundEmojiPackResponse(
      String id, String status, String provider,
      String providerStatus, Long amount, String paymentKey) {
    this.id = id;
    this.status = status;
    this.provider = provider;
    this.providerStatus = providerStatus;
    this.amount = amount;
    this.paymentKey = paymentKey;
  }

  public static RefundEmojiPackResponse of(
      String id, String status, String provider,
      String providerStatus, Long amount, String paymentKey) {
    return RefundEmojiPackResponse.builder()
        .id(id)
        .status(status)
        .provider(provider)
        .providerStatus(providerStatus)
        .amount(amount)
        .paymentKey(paymentKey)
        .build();
  }
}
