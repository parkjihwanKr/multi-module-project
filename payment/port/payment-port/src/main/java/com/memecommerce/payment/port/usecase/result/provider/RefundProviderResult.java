package com.memecommerce.payment.port.usecase.result.provider;

import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundProviderResult {

  private final String provider;
  private final String paymentKey;
  private final String orderId;
  private final String currency;
  private final String method;
  private final String status;
  private final String country;

  private final String cancelReason;
  private final OffsetDateTime canceledAt;
  private final Long cancelAmount;
  private final Long taxFreeAmount;
  private final String cancelStatus;

  public static RefundProviderResult of(
      String provider,
      String paymentKey,
      String orderId,
      String currency,
      String method,
      String status,
      String country,
      String cancelReason,
      OffsetDateTime canceledAt,
      Long cancelAmount,
      Long taxFreeAmount,
      String cancelStatus) {
    return RefundProviderResult.builder()
        .provider(provider)
        .paymentKey(paymentKey)
        .orderId(orderId)
        .currency(currency)
        .method(method)
        .status(status)
        .country(country)
        .cancelReason(cancelReason)
        .canceledAt(canceledAt)
        .cancelAmount(cancelAmount)
        .taxFreeAmount(taxFreeAmount)
        .cancelStatus(cancelStatus)
        .build();
  }
}
