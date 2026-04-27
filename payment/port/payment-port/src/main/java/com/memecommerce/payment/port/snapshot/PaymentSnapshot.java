package com.memecommerce.payment.port.snapshot;

import com.memecommerce.payment.domain.entity.Payment;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentSnapshot {
  private final String id;
  private final String status;
  private final String provider;
  private final String providerStatus;
  private final long ver;
  private final Long amount;

  public static PaymentSnapshot from(Payment payment){
    return PaymentSnapshot.builder()
        .id(payment.getId())
        .status(payment.getStatus().getCode())
        .provider(payment.getProvider().getCode())
        .providerStatus(payment.getProviderStatus())
        .ver(payment.getVer())
        .amount(payment.getAmount().longValue())
        .build();
  }
}
