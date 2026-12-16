package com.memecommerce.payment.infra.export.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.export.repository.PaymentDdbAdapterV1;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.export.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.export.usecase.command.RefundTargetPaymentCommand;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import com.memecommerce.payment.port.export.usecase.command.UpdateRefundPaymentCommand;
import com.memecommerce.payment.port.export.usecase.query.GetPaymentQuery;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboundPortImplV1 implements PaymentOutboundPortV1 {

  private final Clock clock;
  private final PaymentDdbAdapterV1 adapter;

  @Override
  public RefundPaymentSnapshot getRefundSnapshot(GetPaymentQuery query) {
    Payment payment =
        adapter
            .findById(query.getTargetItemId())
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    return RefundPaymentSnapshot.of(
        payment.getId(),
        payment.getTargetItemId(),
        payment.getSub(),
        payment.getPaymentIntentId(),
        payment.getProvider() == null ? null : payment.getProvider().getCode(),
        payment.getPaymentMethod(),
        payment.getPaymentKeyId(),
        payment.getRequestedRefundAmount() == null
            ? (payment.getAmount() == null ? null : payment.getAmount().longValueExact())
            : payment.getRequestedRefundAmount(),
        payment.getCurrency(),
        payment.getRefundReason(),
        payment.getVer());
  }

  @Override
  public PaymentSnapshot getById(String id) {
    Payment payment =
        adapter
            .findById(id)
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    return PaymentSnapshot.of(
        payment.getId(),
        payment.getItemTargetType() == null ? null : payment.getItemTargetType().getCode(),
        payment.getTargetId(),
        payment.getStatus() == null ? null : payment.getStatus().getCode(),
        payment.getProvider() == null ? null : payment.getProvider().getCode(),
        payment.getProviderStatusCode(),
        payment.getVer(),
        payment.getAmount() == null ? null : payment.getAmount().longValue(),
        payment.getPaymentKeyId());
  }

  @Override
  public PaymentSnapshot updateRefund(UpdateRefundPaymentCommand command) {
    try {
      Payment updated =
          adapter.markRefunding(
              command.getOrderId(),
              command.getVer(),
              getNow(clock),
              command.getPaymentIntentId(),
              "?ъ슜???섎텋 ?붿껌");
      return PaymentSnapshot.of(
          updated.getId(),
          updated.getItemTargetType() == null ? null : updated.getItemTargetType().getCode(),
          updated.getTargetId(),
          updated.getStatus() == null ? null : updated.getStatus().getCode(),
          updated.getProvider() == null ? null : updated.getProvider().getCode(),
          updated.getProviderStatusCode(),
          updated.getVer(),
          updated.getAmount() == null ? null : updated.getAmount().longValue(),
          updated.getPaymentKeyId());
    } catch (PaymentCustomException e) {
      if (e.getCode() != PaymentExceptionCode.CONFLICT) throw e;
      return handleRefundingConflict(command);
    }
  }

  @Override
  public PaymentSnapshot refundTarget(RefundTargetPaymentCommand command) {
    return requestRefund(
        RequestRefundPaymentCommand.of(
            command.getTargetType(),
            command.getTargetId(),
            command.getCancelReason(),
            command.getIdempotencyKey(),
            "system"));
  }

  @Override
  public PaymentSnapshot requestRefund(RequestRefundPaymentCommand command) {
    Instant now = Instant.now(clock);
    String paymentId = orderPaymentId(command.getTargetId());

    Payment before =
        adapter
            .findById(paymentId)
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    Payment payment =
        adapter.markRefundingAndPutOutbox(
            paymentId,
            before.getVer(),
            now,
            command.getIdempotencyKey(),
            command.getCancelReason());

    return PaymentSnapshot.of(
        payment.getId(),
        payment.getItemTargetType() == null ? null : payment.getItemTargetType().getCode(),
        payment.getTargetId(),
        payment.getStatus() == null ? null : payment.getStatus().getCode(),
        payment.getProvider() == null ? null : payment.getProvider().getCode(),
        payment.getProviderStatusCode(),
        payment.getVer(),
        payment.getAmount() == null ? null : payment.getAmount().longValue(),
        payment.getPaymentKeyId());
  }

  private PaymentSnapshot handleRefundingConflict(UpdateRefundPaymentCommand command) {
    Payment current =
        adapter
            .findById(command.getOrderId())
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    boolean sameIdempotencyKey =
        command.getPaymentIntentId() != null
            && command.getPaymentIntentId().equals(current.getPaymentIntentId());
    boolean alreadyRefunding =
        current.getStatus() == PaymentStatus.REFUNDING
            || current.getStatus() == PaymentStatus.REFUNDED
            || current.getRefundStatus() == RefundStatus.REFUNDING
            || current.getRefundStatus() == RefundStatus.SUCCEEDED;

    if (sameIdempotencyKey && alreadyRefunding) {
      return PaymentSnapshot.of(
          current.getId(),
          current.getItemTargetType() == null ? null : current.getItemTargetType().getCode(),
          current.getTargetId(),
          current.getStatus() == null ? null : current.getStatus().getCode(),
          current.getProvider() == null ? null : current.getProvider().getCode(),
          current.getProviderStatusCode(),
          current.getVer(),
          current.getAmount() == null ? null : current.getAmount().longValue(),
          current.getPaymentKeyId());
    }

    throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
  }

  private Instant getNow(Clock clock) {
    return Instant.now(clock);
  }

  private static String orderPaymentId(String orderId) {
    if (orderId != null && orderId.contains("#")) {
      return orderId;
    }
    return "ORDER#" + orderId;
  }
}
