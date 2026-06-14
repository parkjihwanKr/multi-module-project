package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundOutboxCommand {

  public enum RefundMode {
    FULL, PARTIAL
  }

  private final String orderId;
  private final String orderedSub;

  // 寃곗젣 ?앸퀎
  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;

  // ?섎텋 ?뺤콉 寃곗젙媛?
  private final RefundMode mode;
  private final int refundRate; // 100 or 70 媛숈? ?쇱꽱??
  private final String reason;

  // 硫깅벑/異붿쟻
  private final String idempotencyKey;
  private final Instant requestedAt;

  public static RefundOutboxCommand ofFull(
      String orderId, String orderedSub,
      String paymentKey, String paymentProvider,
      String paymentMethod, String idempotencyKey,
      String reason, Instant requestedAt) {
    return RefundOutboxCommand.builder()
        .orderId(orderId)
        .orderedSub(orderedSub)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .mode(RefundMode.FULL)
        .refundRate(100)
        .reason(reason)
        .idempotencyKey(idempotencyKey)
        .requestedAt(requestedAt)
        .build();
  }

  public static RefundOutboxCommand ofPartial(
      int refundRate, String orderId,
      String orderedSub, String paymentKey,
      String paymentProvider, String paymentMethod,
      String idempotencyKey, String reason, Instant requestedAt) {
    if (refundRate <= 0 || refundRate > 100)
      throw new OrderCustomException(
          OrderExceptionCode.REFUND_RATE_IS_POSITIVE);
    return RefundOutboxCommand.builder()
        .orderId(orderId)
        .orderedSub(orderedSub)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .mode(RefundMode.PARTIAL)
        .refundRate(refundRate)
        .reason(reason)
        .idempotencyKey(idempotencyKey)
        .requestedAt(requestedAt)
        .build();
  }
}
