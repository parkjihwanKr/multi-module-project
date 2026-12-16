package com.memecommerce.order.port.usecase.txn.command;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelPaidTxnCommand {
  private final String orderId;
  private final String targetId;
  private final String orderedSub;
  private final String idempotencyKey;

  private final String paymentId; // payment row pk
  private final String paymentKey;
  private final long amount;

  private final String cancelReason; // 취소 사유 코드
  private final long quantity;

  public static CancelPaidTxnCommand of(
      String orderId,
      String targetId,
      long quantity,
      String orderedSub,
      String idempotencyKey,
      String paymentKey,
      String cancelReason,
      Long amount) {
    return CancelPaidTxnCommand.builder()
        .orderId(orderId)
        .targetId(targetId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .amount(amount)
        .cancelReason(cancelReason)
        .build();
  }

  public static RefundOutboxCommand toRefundOutboxCommand() {
    return null;
  }
}
