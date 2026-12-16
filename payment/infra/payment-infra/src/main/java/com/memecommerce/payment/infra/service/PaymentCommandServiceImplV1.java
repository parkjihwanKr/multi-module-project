package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.repository.PaymentAtomicDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentTxnDdbAdapterV2;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandServiceImplV1 implements PaymentCommandServiceV1 {

  private final Clock clock;
  private final PaymentFactory paymentFactory;
  private final PaymentAtomicDdbAdapterV1 paymentAtomicAdapter;
  private final PaymentTxnDdbAdapterV2 paymentTxnAdapter;

  @Override
  public Payment create(CreatePaymentCommand command) {
    // 1) 주입된 Clock을 기준으로 결제 생성 시각을 정한다.
    Instant now = Instant.now(clock);

    Payment payment =
        paymentFactory.of(
            command.getTargetItemId(),
            command.getOrderId(),
            command.getIdempotencyKey(),
            command.getProductQty(),
            command.getProvider(),
            command.getPrice(),
            command.getProviderPaymentKey(),
            command.getProviderStatus(),
            now);

    paymentAtomicAdapter.create(payment);

    return payment;
  }

  @Override
  public Payment createTarget(CreateTargetPaymentCommand command) {
    // 1) 주입된 Clock을 기준으로 결제 생성 시각을 정한다.
    Instant now = Instant.now(clock);
    PaymentItemTargetType targetType = PaymentItemTargetType.from(command.getTargetType());
    Payment payment =
        paymentFactory.target(
            targetType,
            command.getTargetId(),
            command.getTargetItemId(),
            command.getSub(),
            command.getIdempotencyKey(),
            command.getProductQty(),
            command.getProvider(),
            command.getAmount(),
            command.getCurrency(),
            command.getProviderPaymentKey(),
            command.getProviderStatus(),
            command.getPaymentMethod(),
            command.getApprovedAt(),
            command.getRawReceipt(),
            now);

    paymentTxnAdapter.createTarget(payment);
    return payment;
  }

  @Override
  public Payment confirmSync(ConfirmPaymentCommand command) {
    Payment payment =
        paymentFactory.of(
            command.getOrderId(),
            command.getTargetItemId(),
            command.getIdempotencyKey(),
            command.getProvider(),
            command.getPaymentKey(),
            command.getProviderMethod(),
            command.getCurrency(),
            command.getAmount(),
            command.getApprovedAt(),
            command.getRawReceipt(),
            command.getProductQty(),
            Instant.now(clock));

    if (command.getOrderId().equals(command.getTargetItemId())) {
      payment = payment.toBuilder().itemTargetType(PaymentItemTargetType.ORDER).build();
    }
    paymentTxnAdapter.confirmSync(payment);

    return payment;
  }

  @Override
  public void confirmAsync(String orderId, String outboxId) {
    // 1) 주입된 Clock의 시각으로 결제 상태를 변경한다.
    paymentTxnAdapter.confirmAsync(orderId, outboxId, Instant.now(clock));
  }

  @Override
  public Payment refund(RefundPaymentTxnCommand command) {
    return paymentTxnAdapter.refund(command);
  }
}
