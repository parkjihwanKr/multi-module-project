package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentCommandServiceImplV1 implements PaymentCommandServiceV1 {

  private final PaymentFactory paymentFactory;
  private final PaymentTxnRepositoryV2 paymentTxnRepository;

  @Override
  public Payment confirmSync(ConfirmPaymentCommand command) {
    // 1) Payment 조립
    Payment payment = paymentFactory.of(
        command.getOrderId(), command.getProductId(), command.getIdempotencyKey(),
        command.getProvider(), command.getPaymentKey(), command.getProviderMethod(),
        command.getCurrency(), command.getAmount(), command.getApprovedAt(),
        command.getRawReceipt(), command.getProductQty());

    // 2) Payment 저장 및 후속 처리를 위한 Outbox에 담아서 처리
    paymentTxnRepository.confirmSync(payment);

    // 3) 반환
    return payment;
  }

  @Override
  public void confirmAsync(String orderId, String outboxId) {
    paymentTxnRepository.confirmAsync(orderId, outboxId);
  }
}
