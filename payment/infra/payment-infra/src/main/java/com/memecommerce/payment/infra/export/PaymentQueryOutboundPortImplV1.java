package com.memecommerce.payment.infra.export;

import com.memecommerce.payment.domain.entity.Payment;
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
    // 1) Payment의 조회 - command.orderId = id
    Payment payment = paymentCrudRepository.findById(command.getOrderId())
        .orElseThrow(()-> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    // 2) PaymentSnapshot 반환
    return RefundPaymentSnapshot.from(payment);
  }

  @Override
  public PaymentSnapshot updateRefund(UpdatePaymentQuery query) {
    // 1) expectedVer를 위해 먼저 조회 - 일관성을 위해 조회 비용 추가
    //  - 약간 비효율적인 것을 앎. / 필드가 20개 정도여서 응답 비용이 낮을 것이라 판단
    Payment payment = paymentCrudRepository.getVerById(query.getOrderId())
        .orElseThrow(()-> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    // 2) Refunding 상태 수정
    Payment updated = paymentAtomicRepository.markRefunding(
        payment.getId(), payment.getVer(), getNow(clock), query.getPaymentIntentId());

    // 3) 응답
    return PaymentSnapshot.from(updated);
  }

  private Instant getNow(Clock clock){
    return Instant.now(clock);
  }
}
