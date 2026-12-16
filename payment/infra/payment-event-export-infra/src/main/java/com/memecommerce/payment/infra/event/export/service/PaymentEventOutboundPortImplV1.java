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
  private final Clock clock;
  private final PaymentOutboundDdbAdapterV1 adapter;

  @Override
  public void refund(RefundPaymentEventCommand command) {
    Instant now = Instant.now(clock);
    // Payment PK는 ORDER#<orderId>다. targetId는 환불 대상 상품/이모지 ID이므로 결제 조회에 사용하면 안 된다.
    String paymentId = orderPaymentId(command.getOrderId());

    Payment before =
        adapter
            .findById(paymentId)
            .orElseThrow(() -> new PaymentCustomException(PaymentExceptionCode.NOT_FOUND));

    if (command.getIdempotencyKey().equals(before.getPaymentIntentId())
        && (before.getStatus() == com.memecommerce.payment.domain.entity.PaymentStatus.REFUNDING
            || before.getStatus() == com.memecommerce.payment.domain.entity.PaymentStatus.REFUNDED)) return;
    adapter.markRefundingAndPutOutbox(
        MarkRefundPaymentCommand.builder().id(paymentId).ver(before.getVer()).now(now)
            .paymentKeyId(command.getIdempotencyKey()).refundReason(command.getReasonCode())
            .refundAmount(command.getRefundAmount()).build());
  }

  private static String orderPaymentId(String orderId) {
    if (orderId != null && orderId.contains("#")) {
      return orderId;
    }
    return "ORDER#" + orderId;
  }
}
