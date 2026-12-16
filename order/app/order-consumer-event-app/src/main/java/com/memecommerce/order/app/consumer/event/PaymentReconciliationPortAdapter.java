package com.memecommerce.order.app.consumer.event;

import com.memecommerce.order.port.consumer.event.outbound.PaymentReconciliationOutboundPortV1;
import com.memecommerce.order.port.consumer.event.outbound.PaymentReconciliationSnapshot;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/** 주문 결제 대사 요청을 결제 서비스 계약에 맞게 변환한다. */
@RequiredArgsConstructor
public final class PaymentReconciliationPortAdapter implements PaymentReconciliationOutboundPortV1 {
  private final PaymentProviderGatewayServiceV1 providerService;
  private final PaymentCommandServiceV1 commandService;

  @Override
  public Optional<PaymentReconciliationSnapshot> lookup(String provider, String paymentKey) {
    return providerService.lookup(provider, paymentKey).map(payment ->
        PaymentReconciliationSnapshot.of(payment.orderId(), payment.paymentKey(), payment.status(),
            payment.amount(), payment.currency(), payment.method(), payment.approvedAt(), payment.receipt()));
  }

  @Override
  public void confirm(String orderId, String idempotencyKey, String provider,
      long amount, PaymentReconciliationSnapshot payment) {
    commandService.confirmSync(ConfirmPaymentCommand.of(orderId, orderId, idempotencyKey,
        provider, payment.paymentKey(), payment.currency(), amount, payment.method(),
        payment.approvedAt(), 1L, payment.receipt()));
  }
}
