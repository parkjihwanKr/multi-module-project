package com.memecommerce.payment.port.usecase.response;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.response.mapper.PaymentResponseValueMapper;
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
      Payment payment, String orderStatus, String reservationStatus) {
    return ConfirmTossPaymentResponse.builder()
        .orderId(payment.getTargetId())
        .paymentId(payment.getPaymentKeyId())
        .idempotencyKey(payment.getPaymentIntentId())
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .approvedAt(PaymentResponseValueMapper.instant(payment.getApprovedAt()))
        .paymentMethod(payment.getPaymentMethod())
        .price(PaymentResponseValueMapper.decimal(payment.getAmount()))
        .build();
  }

  public static ConfirmTossPaymentResponse failedFrom(Payment payment) {
    return ConfirmTossPaymentResponse.builder()
        .orderId(payment.getTargetId())
        .paymentId(payment.getPaymentKeyId())
        .idempotencyKey(payment.getPaymentIntentId())
        .paymentMethod(payment.getPaymentMethod())
        .price(PaymentResponseValueMapper.decimal(payment.getAmount()))
        .build();
  }
}
