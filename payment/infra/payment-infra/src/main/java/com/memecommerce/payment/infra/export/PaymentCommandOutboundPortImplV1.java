package com.memecommerce.payment.infra.export;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandOutboundPortImplV1 implements PaymentCommandOutboundPortV1 {

  private final Clock clock;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentTxnRepositoryV2 paymentTxnRepository;

  @Override
  public PaymentSnapshot refund(RefundPaymentCommand command) {
    // 1) PG 사의 환불
    RefundProviderResult refundProviderResult
        = paymentProviderGatewayService.refund(RefundProviderCommand.from(command));

    // 2) PG 사의 환불 토대로 Ddb도 환불 기록
    Payment payment = paymentTxnRepository.refund(
        RefundPaymentTxnCommand.from(command, refundProviderResult, Instant.now(clock)));

    // 3) PaymentSnapshot 반환
    return PaymentSnapshot.from(payment);
  }
}
