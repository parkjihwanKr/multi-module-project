package com.memecommerce.payment.contract.usecase.response;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConfirmTossPaymentResponse {

  private final String orderId;
  private final String paymentId;
  private final String idempotencyKey;
  private final String orderStatus;
  private final String reservationStatus;
  private final String approvedAt;
  private final String paymentMethod;
  private final String price;

  public static ConfirmTossPaymentResponse of(
      String orderId,
      String paymentId,
      String idempotencyKey,
      String orderStatus,
      String reservationStatus,
      Instant approvedAt,
      String paymentMethod,
      BigDecimal price) {
    return ConfirmTossPaymentResponse.builder()
        .orderId(orderId)
        .paymentId(paymentId)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .approvedAt(PaymentResponseValueMapper.instant(approvedAt))
        .paymentMethod(paymentMethod)
        .price(PaymentResponseValueMapper.decimal(price))
        .build();
  }

  public static ConfirmTossPaymentResponse failed(
      String orderId,
      String paymentId,
      String idempotencyKey,
      String paymentMethod,
      BigDecimal price) {
    return ConfirmTossPaymentResponse.builder()
        .orderId(orderId)
        .paymentId(paymentId)
        .idempotencyKey(idempotencyKey)
        .paymentMethod(paymentMethod)
        .price(PaymentResponseValueMapper.decimal(price))
        .build();
  }
}
