package com.memecommerce.payment.infra.export;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentCrudRepositoryV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.payment.port.usecase.query.UpdatePaymentQuery;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentQueryOutboundPortImplV1 implements PaymentQueryOutboundPortV1 {

  private final Clock clock;
  private final PaymentCrudRepositoryV1 paymentCrudRepository;
  private final PaymentAtomicRepositoryV1 paymentAtomicRepository;

  @Override
  public RefundPaymentSnapshot find(GetPaymentQuery command) {
    Payment payment = paymentCrudRepository.getVerById(command.getOrderId())
        .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    return RefundPaymentSnapshot.from(payment);
  }

  @Override
  public PaymentSnapshot updateRefund(UpdatePaymentQuery query) {
    Payment payment = paymentCrudRepository.getVerById(query.getOrderId())
        .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    try {
      Payment updated = paymentAtomicRepository.markRefunding(
          payment.getId(), payment.getVer(), getNow(clock), query.getPaymentIntentId());
      return PaymentSnapshot.from(updated);
    } catch (PaymentCustomException e) {
      if (e.getCode() != PaymentExceptionCode.CONFLICT) {
        throw e;
      }
      return handleRefundingConflict(query);
    }
  }

  private PaymentSnapshot handleRefundingConflict(UpdatePaymentQuery query) {
    Payment current = paymentCrudRepository.getVerById(query.getOrderId())
        .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    boolean sameIdempotencyKey =
        query.getPaymentIntentId() != null
            && query.getPaymentIntentId().equals(current.getPaymentIntentId());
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
