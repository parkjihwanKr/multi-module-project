package com.memecommerce.payment.domain.port;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@EqualsAndHashCode
@RequiredArgsConstructor
public final class ProviderConfirmResult {
  private final String provider;
  private final String providerPaymentKey;  // PG 결제키
  private final String rawReceipt;          // 원본 응답(로그/감사용)
  private final String approvedAt;
  private final String providerStatus;
}
