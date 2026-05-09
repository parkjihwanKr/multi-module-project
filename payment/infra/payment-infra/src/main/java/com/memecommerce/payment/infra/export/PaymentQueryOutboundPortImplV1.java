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
    Payment payment = getByOrderId(query.getOrderId());
    return RefundPaymentSnapshot.from(payment);
  }

  @Override
  public PaymentSnapshot get(GetPaymentQuery query) {
    Payment payment = getByOrderId(query.getOrderId());
    return PaymentSnapshot.from(payment);
  }

  private Payment getByOrderId(String orderId) {
    return paymentQueryRepository.getPaymentWithVerById(orderId)
        .orElseThrow(()-> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));
  }
}
