package com.memecommerce.payment.port.usecase.result;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConfirmTxnResult {

  private final String orderId;
  private final String paymentId;
  private final String outboxId;
  private final String idempotencyKey;
  private final String orderStatus;
  private final String reservationStatus;
  private final Instant approvedAt;

  public static ConfirmTxnResult of(
      String orderId, String paymentId, String outboxId, String idempotencyKey,
      String orderStatus, String reservationStatus){
    return ConfirmTxnResult.builder()
        .orderId(orderId)
        .paymentId(paymentId)
        .outboxId(outboxId)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .reservationStatus(reservationStatus)
        .approvedAt(Instant.now())
        .build();
  }
}
