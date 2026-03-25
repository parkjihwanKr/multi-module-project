package com.memecommerce.payment.port.usecase.result;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.projection.CreatePaymentProjection;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConfirmTossPaymentResult {

  private final String orderId;
  private final String paymentId;
  // private final String outboxId;
  private final String idempotencyKey;
  private final String orderStatus;
  private final String reservationStatus;
  private final Instant approvedAt;
  private final String paymentMethod;
  private final BigDecimal price;

  public static ConfirmTossPaymentResult of(
      Payment payment, String orderStatus, String reservationStatus) {
    return ConfirmTossPaymentResult.builder()
        .orderId(payment.getId())
        .paymentId(payment.getPaymentKeyId())
        .idempotencyKey(payment.getPaymentIntentId())
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .approvedAt(payment.getApprovedAt())
        .paymentMethod(payment.getPaymentMethod())
        .price(payment.getAmount())
        .build();
  }

  public static ConfirmTossPaymentResult failedFrom(Payment payment) {
    return ConfirmTossPaymentResult.builder()
        .orderId(payment.getId())
        .paymentId(payment.getPaymentKeyId())
        // .outboxId(null)
        .idempotencyKey(payment.getPaymentIntentId())
        // .orderStatus(null)
        // .reservationStatus(txnResult.getReservationStatus())
        // .approvedAt(txnResult.getApprovedAt())
        .paymentMethod(payment.getPaymentMethod())
        .price(payment.getAmount())
        .build();
  }

  public static ConfirmTossPaymentResult failedFrom(
      CreatePaymentProjection createPaymentProjection) {
    return ConfirmTossPaymentResult.builder()
//        .orderId(payment.getOrderId())
//        .paymentId(payment.getPaymentKeyId())
//        // .outboxId(null)
//        .idempotencyKey(payment.getPaymentIntentId())
//        // .orderStatus(null)
//        // .reservationStatus(txnResult.getReservationStatus())
//        // .approvedAt(txnResult.getApprovedAt())
//        .paymentMethod(payment.getPaymentMethod())
//        .price(payment.getAmount())
        .build();
  }
}
