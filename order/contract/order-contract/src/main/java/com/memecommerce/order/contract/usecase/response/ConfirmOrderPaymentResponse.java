package com.memecommerce.order.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentResponse {
  private final String orderId;
  private final String paymentId;
  private final String paymentStatus;
  private final String providerStatus;
  private final String orderStatus;
  private final String reservationStatus;
  private final Long amount;

  @Builder
  private ConfirmOrderPaymentResponse(
      String orderId,
      String paymentId,
      String paymentStatus,
      String providerStatus,
      String orderStatus,
      String reservationStatus,
      Long amount) {
    this.orderId = orderId;
    this.paymentId = paymentId;
    this.paymentStatus = paymentStatus;
    this.providerStatus = providerStatus;
    this.orderStatus = orderStatus;
    this.reservationStatus = reservationStatus;
    this.amount = amount;
  }

  public static ConfirmOrderPaymentResponse paymentFailed(
      String orderId,
      String paymentId,
      String paymentStatus,
      String providerStatus,
      String orderStatus,
      String reservationStatus,
      Long amount) {
    return from(
        orderId, paymentId, paymentStatus, providerStatus, orderStatus, reservationStatus, amount);
  }

  public static ConfirmOrderPaymentResponse paymentSucceed(
      String orderId,
      String paymentId,
      String paymentStatus,
      String providerStatus,
      String orderStatus,
      String reservationStatus,
      Long amount) {
    return from(
        orderId, paymentId, paymentStatus, providerStatus, orderStatus, reservationStatus, amount);
  }

  private static ConfirmOrderPaymentResponse from(
      String orderId,
      String paymentId,
      String paymentStatus,
      String providerStatus,
      String orderStatus,
      String reservationStatus,
      Long amount) {
    return ConfirmOrderPaymentResponse.builder()
        .orderId(orderId)
        .paymentId(paymentId)
        .paymentStatus(paymentStatus)
        .providerStatus(providerStatus)
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .amount(amount)
        .build();
  }
}
