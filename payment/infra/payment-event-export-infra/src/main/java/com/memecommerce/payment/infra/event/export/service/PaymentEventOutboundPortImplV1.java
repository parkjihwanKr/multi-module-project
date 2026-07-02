package com.memecommerce.payment.infra.event.export.service;

import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.port.event.export.usecase.command.RefundPaymentEventCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentEventOutboundPortImplV1 implements PaymentEventOutboundPortV1 {
  private static final String PAYMENT_TARGET_TYPE_ORDER = "ORDER";

  private final PaymentOutboundPortV1 paymentOutboundPort;

  @Override
  public void refund(RefundPaymentEventCommand command) {
    paymentOutboundPort.requestRefund(
        RequestRefundPaymentCommand.of(
            PAYMENT_TARGET_TYPE_ORDER,
            command.getOrderId(),
            command.getReasonCode(),
            command.getIdempotencyKey(),
            command.getOrderedSub()));
  }
}
