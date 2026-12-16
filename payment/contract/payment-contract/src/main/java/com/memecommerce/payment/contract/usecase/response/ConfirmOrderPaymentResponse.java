package com.memecommerce.payment.contract.usecase.response;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentResponse {
  private final String paymentId;
  private final String orderId;
  private final String targetItemId;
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
      String targetItemId,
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
    this.targetItemId = targetItemId;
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

  public static ConfirmOrderPaymentResponse failed(
      String paymentId,
      String orderId,
      String targetItemId,
      String idempotencyKey,
      BigDecimal amount,
      String currency,
      String provider,
      String paymentKey,
      String paymentMethod,
      String paymentStatus,
      String providerStatus) {
    return of(
        paymentId,
        orderId,
        targetItemId,
        idempotencyKey,
        amount,
        currency,
        provider,
        paymentKey,
        paymentMethod,
        paymentStatus,
        providerStatus,
        null,
        null);
  }

  public static ConfirmOrderPaymentResponse of(
      String paymentId,
      String orderId,
      String targetItemId,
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
    return ConfirmOrderPaymentResponse.builder()
        .paymentId(paymentId)
        .orderId(orderId)
        .targetItemId(targetItemId)
        .idempotencyKey(idempotencyKey)
        .amount(amount)
        .currency(currency)
        .provider(provider)
        .paymentKey(paymentKey)
        .paymentMethod(paymentMethod)
        .paymentStatus(paymentStatus)
        .providerStatus(providerStatus)
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .build();
  }
}
