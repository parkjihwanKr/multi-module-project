package com.memecommerce.payment.port.usecase.response;

import com.memecommerce.payment.domain.entity.Payment;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentResponse {
  private final String paymentId;
  private final String orderId;
  private final String itemTargetId;
  private final String idempotencyKey;
  private final BigDecimal amount;
  private final String currency;
  private final String provider;
  private final String paymentKey;
  private final String paymentMethod;
  private final String paymentStatus;
  private final String providerStatus;
  private final String orderStatus;
  private final String reservationStatus;

  @Builder
  private ConfirmOrderPaymentResponse(
      String paymentId,
      String orderId,
      String itemTargetId,
      String idempotencyKey,
      BigDecimal amount,
      String currency,
      String provider,
      String paymentKey,
      String paymentMethod,
      String paymentStatus,
      String providerStatus,
      String orderStatus,
      String reservationStatus) {
    this.paymentId = paymentId;
    this.orderId = orderId;
    this.itemTargetId = itemTargetId;
    this.idempotencyKey = idempotencyKey;
    this.amount = amount;
    this.currency = currency;
    this.provider = provider;
    this.paymentKey = paymentKey;
    this.paymentMethod = paymentMethod;
    this.paymentStatus = paymentStatus;
    this.providerStatus = providerStatus;
    this.orderStatus = orderStatus;
    this.reservationStatus = reservationStatus;
  }

  public static ConfirmOrderPaymentResponse failedFrom(Payment failed) {
    return from(failed, null, null);
  }

  public static ConfirmOrderPaymentResponse of(
      Payment after, String orderStatus, String reservationStatus) {
    return from(after, orderStatus, reservationStatus);
  }

  private static ConfirmOrderPaymentResponse from(
      Payment payment, String orderStatus, String reservationStatus) {
    return ConfirmOrderPaymentResponse.builder()
        .paymentId(payment.getId())
        .orderId(payment.getTargetId())
        .itemTargetId(payment.getItemTargetId())
        .idempotencyKey(payment.getPaymentIntentId())
        .amount(payment.getAmount())
        .currency(payment.getCurrency())
        .provider(payment.getProvider() == null ? null : payment.getProvider().getCode())
        .paymentKey(payment.getPaymentKeyId())
        .paymentMethod(payment.getPaymentMethod())
        .paymentStatus(payment.getStatus() == null ? null : payment.getStatus().getCode())
        .providerStatus(payment.getProviderStatusCode())
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .build();
  }
}
