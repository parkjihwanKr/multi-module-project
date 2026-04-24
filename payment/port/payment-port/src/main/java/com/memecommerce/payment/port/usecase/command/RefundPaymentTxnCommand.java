package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import java.time.Instant;
import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundPaymentTxnCommand {

  private final String orderId;          // Payment PK로 쓰고 있다면 paymentId로 써도 됨
  private final String provider;         // TOSS/KAKAO/NAVER
  private final String providerPaymentKey;

  // 멱등 핵심
  private final String idempotencyKey;   // cmd에서 온 값 (또는 서버가 만든 값)

  // 환불 결과 핵심
  private final Long cancelAmount;
  private final String cancelStatus;
  private final OffsetDateTime canceledAt;
  private final String cancelReason;

  // 수정 날짜
  private final Instant now;
  private final Long expectedVer;

  @Builder
  private RefundPaymentTxnCommand(
      String orderId,
      String provider,
      String providerPaymentKey,
      String idempotencyKey,
      Long cancelAmount,
      String cancelStatus,
      OffsetDateTime canceledAt,
      String cancelReason,
      Instant now,
      Long expectedVer
  ) {
    this.orderId = orderId;
    this.provider = provider;
    this.providerPaymentKey = providerPaymentKey;
    this.idempotencyKey = idempotencyKey;
    this.cancelAmount = cancelAmount;
    this.cancelStatus = cancelStatus;
    this.canceledAt = canceledAt;
    this.cancelReason = cancelReason;
    this.now = now;
    this.expectedVer = expectedVer;
  }

  public static RefundPaymentTxnCommand from(
      RefundPaymentCommand original,
      RefundProviderResult providerResult, Instant now) {
    // original에서 idempotencyKey를 반드시 가져오도록(없으면 서버 생성값을 넣는 방식도 가능)
    return RefundPaymentTxnCommand.builder()
        .orderId(original.getOrderId())
        .provider(providerResult.getProvider())
        .providerPaymentKey(providerResult.getPaymentKey())
        .idempotencyKey(original.getIdempotencyKey())
        .cancelAmount(providerResult.getCancelAmount())
        .cancelStatus(providerResult.getCancelStatus())
        .canceledAt(providerResult.getCanceledAt())
        .cancelReason(providerResult.getCancelReason())
        .now(now)
        .expectedVer(original.getExpectedVer())
        .build();
  }
}
