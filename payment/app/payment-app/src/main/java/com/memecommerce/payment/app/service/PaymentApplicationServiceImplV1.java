package com.memecommerce.payment.app.service;

import com.memecommerce.order.port.export.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV1;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmCommand;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;
import com.memecommerce.payment.port.usecase.result.ConfirmTxnResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentApplicationServiceImplV1 implements PaymentApplicationServiceV1 {
  private final PaymentCommandServiceV1 paymentCommandService;
  private final OrderOutboundPortV1 orderOutboundPort;

  private final PaymentTxnRepositoryV1 paymentTxnRepository;

  @Override
  public ConfirmTossPaymentResult confirm(ConfirmCommand command) {
    // 1) Order 존재 유무 및 검증
    OrderSnapshot orderSnapshot
        = orderOutboundPort.findByIdAndValidIdempotencyKey(
            command.getOrderId(), command.getIdempotencyKey());

    // 2) Payment Confirm을 외부 PG에 요청
    Payment payment = paymentCommandService.confirmAndApply(
        ConfirmCommand.toConfirmSpec(
            command, orderSnapshot.getProductId(),
            orderSnapshot.getProductQty(), command.getProvider()));

    // 3) TxnRepository
    // 먼저 실행 : InventoryReservation : 재고 존재?
    // Payment 해당 주문 결제, Order Status : PAID, Inventory 재고 차감
    if(!payment.getStatus().equals(PaymentStatus.SUCCEEDED))
      return ConfirmTossPaymentResult.failedFrom(payment);

    ConfirmTxnResult txnResult
        = paymentTxnRepository.applyConfirmedPayment(
            ConfirmCommand.toConfirmTxnCommand(
                payment, orderSnapshot.getId(), command.getIdempotencyKey()));

    // 4) 응답 반환
    return ConfirmTossPaymentResult.of(
        txnResult, payment.getPaymentMethod(), payment.getAmount());
  }
}
