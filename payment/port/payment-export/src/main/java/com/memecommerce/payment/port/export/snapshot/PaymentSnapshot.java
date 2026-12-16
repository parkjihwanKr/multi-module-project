package com.memecommerce.payment.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentSnapshot {
  private final String id;
  private final String targetType;
  private final String targetId;
  private final String status;
  private final String provider;
  private final String providerStatus;
  private final long ver;
  private final Long amount;
  private final String paymentKey;

  public static PaymentSnapshot of(
      String id,
      String targetType,
      String targetId,
      String status,
      String provider,
      String providerStatus,
      long ver,
      Long amount,
      String paymentKey) {
    return PaymentSnapshot.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .status(status)
        .provider(provider)
        .providerStatus(providerStatus)
        .ver(ver)
        .amount(amount)
        .paymentKey(paymentKey)
        .build();
  }
}
