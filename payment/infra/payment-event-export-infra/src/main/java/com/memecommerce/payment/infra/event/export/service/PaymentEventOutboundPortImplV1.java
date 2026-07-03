package com.memecommerce.payment.infra.event.export.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.event.export.repository.PaymentOutboundDdbAdapterV1;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.port.event.export.usecase.command.MarkRefundPaymentCommand;
import com.memecommerce.payment.port.event.export.usecase.command.RefundPaymentEventCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentEventOutboundPortImplV1 implements PaymentEventOutboundPortV1 {
  private static final String PAYMENT_TARGET_TYPE_ORDER = "ORDER";

  private final Clock clock;
  private final PaymentOutboundDdbAdapterV1 adapter;

  @Override
  public void refund(RefundPaymentEventCommand command) {
    Instant now = Instant.now(clock);
    String paymentId = orderPaymentId(command.getTargetId());

    Payment before =
        adapter.findById(paymentId)
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    adapter.markRefundingAndPutOutbox(
        MarkRefundPaymentCommand.of(
            paymentId,
            before.getVer(),
            now,
            command.getIdempotencyKey(),
            command.getReasonCode()));
  }

  private static String orderPaymentId(String orderId) {
    if (orderId != null && orderId.contains("#")) {
      return orderId;
    }
    return "ORDER#" + orderId;
  }
}
