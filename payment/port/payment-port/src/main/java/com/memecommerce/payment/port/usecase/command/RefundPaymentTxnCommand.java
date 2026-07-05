package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import java.time.Instant;
import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundPaymentTxnCommand {

  private final String orderId;
  private final String provider;
  private final String providerPaymentKey;
  private final String idempotencyKey;

  private final Long cancelAmount;
  private final String cancelStatus;
  private final OffsetDateTime canceledAt;
  private final String cancelReason;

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
      Long expectedVer) {

    validateAll(
        orderId,
        provider,
        providerPaymentKey,
        idempotencyKey,
        cancelAmount,
        cancelStatus,
        canceledAt,
        cancelReason,
        now,
        expectedVer);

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

  private static void validateAll(
      String orderId,
      String provider,
      String providerPaymentKey,
      String idempotencyKey,
      Long cancelAmount,
      String cancelStatus,
      OffsetDateTime canceledAt,
      String cancelReason,
      Instant now,
      Long expectedVer) {

    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonNull("now", now));

    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("providerPaymentKey", providerPaymentKey),
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            () -> PaymentAssert.requirePositiveAmount("cancelAmount", cancelAmount),
            () -> ValidationAssert.requireNonBlank("cancelStatus", cancelStatus),
            () -> ValidationAssert.requireNonNull("canceledAt", canceledAt),
            () -> ValidationAssert.requireNonBlank("cancelReason", cancelReason),
            () -> ValidationAssert.requirePositive("expectedVer", expectedVer));

    errors.merge(paymentErrors);

    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static RefundPaymentTxnCommand from(
      RefundPaymentCommand original,
      RefundProviderResult providerResult,
      Instant now) {

    ValidationAssert.requireNonNull("original", original);
    ValidationAssert.requireNonNull("providerResult", providerResult);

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