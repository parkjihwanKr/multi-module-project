package com.memecommerce.payment.app;

import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.query.CreatePaymentQuery;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentConfirmApplicationServiceImplV1 implements PaymentApplicationServiceV1 {
  private final PaymentQueryServiceV1 paymentQueryService;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;

  @Override
  public ConfirmTossPaymentResult confirm(ConfirmPaymentCommand command) {
    // 1) Order 존재 유무 및 검증 - OrderStatus.PREPARE
    // Order를 '재고 예약'한 상태
    OrderSnapshot orderSnapshot
        = orderQueryOutboundPort.findByIdAndValidIdempotencyKey(
        command.getOrderId(), command.getIdempotencyKey());

    // 2) 재고 예약이 존재하는지 확인
    InventoryReservationSnapshot inventoryReservationSnapshot
        = inventoryReservationQueryOutboundPort.find(
        GetInventoryReservationQuery.of(
            orderSnapshot.getId(), orderSnapshot.getProductQty()));

    // 3) Payment Confirm을 외부 PG에 요청
    ConfirmProviderResult providerConfirmResult
        = paymentProviderGatewayService.confirmAndApply(
        ConfirmApplyProviderCommand.from(
            command, inventoryReservationSnapshot.getProductId(),
            orderSnapshot.getPrice(), inventoryReservationSnapshot.getReservedQty()));

    // 3-1) 실패 상태의 저장 및 리턴
    if(providerConfirmResult.getProviderStatus().equals("FAILED")) {
      Payment failedPayment
          = paymentQueryService.save(CreatePaymentQuery.of(
          orderSnapshot.getId(),
          orderSnapshot.getIdempotencyKey(),
          orderSnapshot.getProductId(),
          orderSnapshot.getPrice(),
          orderSnapshot.getProductQty(),
          providerConfirmResult.getProvider(),
          providerConfirmResult.getProviderPaymentKey(),
          providerConfirmResult.getProviderStatus()));
      return ConfirmTossPaymentResult.failedFrom(failedPayment);
    }

    // 4) PG사의 결제 요청 성공에 따른 결과를 내부 DB에 저장 및 outbox 처리
    Payment payment = paymentCommandService.confirmSync(
        ConfirmPaymentCommand.of(
            orderSnapshot.getId(),
            orderSnapshot.getProductId(),
            orderSnapshot.getIdempotencyKey(),
            providerConfirmResult.getProvider(),
            providerConfirmResult.getProviderPaymentKey(),
            providerConfirmResult.getCurrency(),
            providerConfirmResult.getAmount(),
            providerConfirmResult.getMethod(),
            providerConfirmResult.getApprovedAt(),
            orderSnapshot.getProductQty(),
            providerConfirmResult.getRawReceipt()
        ));

    // 5) 응답 반환 ConfirmTossPaymentResult -> ConfirmPaymentResult로 수정
    return ConfirmTossPaymentResult.of(
        payment, orderSnapshot.getStatus(), inventoryReservationSnapshot.getStatus());
  }
}
