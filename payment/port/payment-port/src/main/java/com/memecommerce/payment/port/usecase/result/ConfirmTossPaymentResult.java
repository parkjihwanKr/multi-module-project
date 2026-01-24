package com.memecommerce.payment.port.usecase.result;

import com.memecommerce.payment.domain.entity.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConfirmTossPaymentResult {

  private final String orderId;
  private final String paymentId;
  private final String outboxId;
  private final String idempotencyKey;
  private final String orderStatus;
  private final String reservationStatus;
  private final Instant approvedAt;
  private final String paymentMethod;
  private final BigDecimal price;

  public static ConfirmTossPaymentResult of(
      ConfirmTxnResult txnResult, String paymentMethod, BigDecimal price) {
    return ConfirmTossPaymentResult.builder()
        .orderId(txnResult.getOrderId())
        .paymentId(txnResult.getPaymentId())
        .outboxId(txnResult.getOutboxId())
        .idempotencyKey(txnResult.getIdempotencyKey())
        .orderStatus(txnResult.getOrderStatus())
        .reservationStatus(txnResult.getReservationStatus())
        .approvedAt(txnResult.getApprovedAt())
        .paymentMethod(paymentMethod)
        .price(price)
        .build();
  }

  public static ConfirmTossPaymentResult failedFrom(Payment payment) {
    return ConfirmTossPaymentResult.builder()
        .orderId(payment.getOrderId())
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
}
