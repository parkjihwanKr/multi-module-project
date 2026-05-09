package com.memecommerce.payment.infra.export;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.MarkRefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundProviderCommand;
import com.memecommerce.payment.port.usecase.command.UpdateRefundPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandOutboundPortImplV1 implements PaymentCommandOutboundPortV1 {

  private final Clock clock;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentQueryRepositoryV1 paymentQueryRepository;
  private final PaymentAtomicRepositoryV1 paymentAtomicRepository;
  private final PaymentTxnRepositoryV2 paymentTxnRepository;

  @Override
  public PaymentSnapshot refund(RefundPaymentCommand command) {
    // 1) PG 사의 환불
    RefundProviderResult refundProviderResult
        = paymentProviderGatewayService.refund(RefundProviderCommand.from(command));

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

  private Instant getNow(Clock clock) {
    return Instant.now(clock);
  }
}
