package com.memecommerce.payment.app;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.export.PaymentRefundOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentRefundOutboundPortImplV1 implements PaymentRefundOutboundPortV1 {

  private final Clock clock;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCommandServiceV1 paymentCommandService;

  @Override
  public PaymentSnapshot refund(RefundPaymentCommand command) {
    // 1) PG 환불 요청
    RefundProviderResult refundProviderResult =
        paymentProviderGatewayService.refund(RefundOrderProviderCommand.from(command));

    // 2) Payment 환불 결과 저장
    Payment payment =
        paymentCommandService.refund(
            RefundPaymentTxnCommand.from(command, refundProviderResult, Instant.now(clock)));

    return PaymentSnapshot.from(payment);
  }
}
