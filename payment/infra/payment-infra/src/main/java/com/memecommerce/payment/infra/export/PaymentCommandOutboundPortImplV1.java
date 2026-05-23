package com.memecommerce.payment.infra.export;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.PaymentTargetType;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.MarkRefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.command.RefundTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.UpdateRefundPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandOutboundPortImplV1 implements PaymentCommandOutboundPortV1 {

  private final Clock clock;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentQueryRepositoryV1 paymentQueryRepository;
  private final PaymentAtomicRepositoryV1 paymentAtomicRepository;
  private final PaymentTxnRepositoryV2 paymentTxnRepository;

  @Override
  public PaymentSnapshot refund(RefundPaymentCommand command) {
    // 1) PG 사의 환불
    RefundProviderResult refundProviderResult
        = paymentProviderGatewayService.refund(RefundOrderProviderCommand.from(command));

    // 2) PG 사의 환불 토대로 Ddb도 환불 기록
    Payment payment = paymentTxnRepository.refund(
        RefundPaymentTxnCommand.from(command, refundProviderResult, getNow(clock)));

    // 3) PaymentSnapshot 반환
    return PaymentSnapshot.from(payment);
  }

  @Override
  public PaymentSnapshot updateRefund(UpdateRefundPaymentCommand command) {
    try {
      Payment updated = paymentAtomicRepository.markRefunding(
          MarkRefundPaymentCommand.of(
              command.getOrderId(), command.getVer(),
              getNow(clock), command.getPaymentIntentId()));
      return PaymentSnapshot.from(updated);
    } catch (PaymentCustomException e) {
      if (e.getCode() != PaymentExceptionCode.CONFLICT) {
        throw e;
      }
      return handleRefundingConflict(command);
    }
  }

  @Override
  public PaymentSnapshot create(CreatePaymentCommand command) {
    return PaymentSnapshot.from(paymentCommandService.create(command));
  }

  @Override
  public PaymentSnapshot createTarget(CreateTargetPaymentCommand command) {
    try {
      return PaymentSnapshot.from(paymentCommandService.createTarget(command));
    } catch (PaymentCustomException e) {
      if (e.getCode() != PaymentExceptionCode.CONFLICT) {
        throw e;
      }
      return handleCreateTargetConflict(command);
    }
  }

  @Override
  public PaymentSnapshot confirmSync(ConfirmPaymentCommand command) {
    return PaymentSnapshot.from(paymentCommandService.confirmSync(command));
  }

  @Override
  public PaymentSnapshot refundTarget(RefundTargetPaymentCommand command) {
    return PaymentSnapshot.from(paymentCommandService.refundTarget(command));
  }

  private PaymentSnapshot handleRefundingConflict(UpdateRefundPaymentCommand command) {
    Payment current =
        paymentQueryRepository.getPaymentWithVerById(command.getOrderId())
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
      return PaymentSnapshot.from(current);
    }

    throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
  }

  private PaymentSnapshot handleCreateTargetConflict(CreateTargetPaymentCommand command) {
    PaymentTargetType targetType = PaymentTargetType.from(command.getTargetType());
    Payment current =
        paymentQueryRepository
            .getPaymentWithVerByTarget(targetType, command.getTargetId())
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    boolean sameIdempotencyKey =
        command.getIdempotencyKey() != null
            && command.getIdempotencyKey().equals(current.getPaymentIntentId());
    boolean samePaymentKey =
        command.getProviderPaymentKey() != null
            && command.getProviderPaymentKey().equals(current.getPaymentKeyId());
    boolean sameAmount =
        command.getAmount() != null
            && current.getAmount() != null
            && command.getAmount().compareTo(current.getAmount()) == 0;
    boolean alreadySucceeded = current.getStatus() == PaymentStatus.SUCCEEDED;

    if (sameIdempotencyKey && samePaymentKey && sameAmount && alreadySucceeded) {
      return PaymentSnapshot.from(current);
    }

    throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
  }

  private Instant getNow(Clock clock) {
    return Instant.now(clock);
  }
}
