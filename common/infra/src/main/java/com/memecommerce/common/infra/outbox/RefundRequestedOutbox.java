package com.memecommerce.common.infra.outbox;

import java.time.Instant;

public record RefundRequestedOutbox(
    String eventId,          // = orderId (멱등)
    String type,             // "REFUND_REQUESTED"
    String orderId,
    String paymentId,        // payment table pk (너희 구조에 맞춰)
    String paymentKey,
    long amount,
    String cancelReason,     // code
    long createdAtEpochMs
) {
  public static RefundRequestedOutbox of(
      String orderId, String paymentId, String paymentKey, long amount, String cancelReason, Instant now) {
    return new RefundRequestedOutbox(
        orderId, "REFUND_REQUESTED",
        orderId, paymentId,
        paymentKey, amount,
        cancelReason, now.toEpochMilli());
  }
}

