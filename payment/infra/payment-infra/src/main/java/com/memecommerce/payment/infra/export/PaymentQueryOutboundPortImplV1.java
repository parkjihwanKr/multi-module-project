package com.memecommerce.payment.infra.export;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentQueryOutboundPortImplV1 implements PaymentQueryOutboundPortV1 {

  private final PaymentQueryRepositoryV1 paymentQueryRepository;

  @Override
  public RefundPaymentSnapshot getRefundSnapshot(GetPaymentQuery query) {
    Payment payment = paymentQueryRepository.getPaymentWithVerById(query.getOrderId())
        .orElseThrow(()-> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));
    return RefundPaymentSnapshot.from(payment);
  }

  @Override
  public PaymentSnapshot get(GetPaymentQuery query) {
    return getByOrderId(query.getOrderId());
  }

  @Override
  public PaymentSnapshot getByOrderId(String orderId) {
    Payment payment = paymentQueryRepository.getPaymentWithVerById("ORDER#"+orderId)
        .orElseThrow(()-> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));
    return PaymentSnapshot.from(payment);
  }
}
