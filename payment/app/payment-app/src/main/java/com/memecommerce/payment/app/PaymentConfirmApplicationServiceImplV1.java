package com.memecommerce.payment.app;

import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.payment.port.usecase.request.ConfirmPaymentRequest;
import com.memecommerce.payment.port.usecase.response.ConfirmTossPaymentResponse;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentConfirmApplicationServiceImplV1 implements PaymentApplicationServiceV1 {
  private final ConfirmPaymentPolicy confirmPolicy;
  private final PaymentQueryServiceV1 paymentQueryService;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;

  @Override
  public ConfirmTossPaymentResponse confirm(ConfirmPaymentRequest request) {
    // 1) 주문 검증 및 조회
    OrderSnapshot orderSnapshot =
        orderQueryOutboundPort.findByIdAndValidIdempotencyKey(
            request.getOrderId(), request.getIdempotencyKey());

    // 2) 상품 판매 상태 조회
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(orderSnapshot.getProductId());

    // 3) 재고 예약 확인
    InventoryReservationSnapshot inventoryReservationSnapshot =
        inventoryReservationQueryOutboundPort.find(
            GetInventoryReservationQuery.of(
                orderSnapshot.getId(), orderSnapshot.getProductQty()));

    // 4) 결제 대기 내역 조회
    GetPaymentQuery paymentQuery =
        GetPaymentQuery.of(
            orderSnapshot.getId(),
            orderSnapshot.getProductId(),
            request.getIdempotencyKey());
    Payment before = paymentQueryService.getByIdentityId(paymentQuery);

    // 5) PG 승인 요청
    ConfirmProviderResult providerConfirmResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.from(
                request, orderSnapshot.getProductId(),
                orderSnapshot.getPrice(), inventoryReservationSnapshot.getReservedQty()));

    // 6) 결제 확정 계획 검증 및 생성
    ConfirmPaymentPlan plan =
        confirmPolicy.plan(
            orderSnapshot, productSnapshot,
            inventoryReservationSnapshot, before, providerConfirmResult);

    // 7) 실패 결제 기록
    if (plan.getProviderStatus().equals("FAILED")) {
      Payment failedPayment =
          paymentCommandService.create(
              CreatePaymentCommand.of(
                  plan.getOrderId(), plan.getIdempotencyKey(),
                  plan.getProductId(), plan.getPrice(),
                  plan.getProductQty(), plan.getProvider(),
                  plan.getProviderPaymentKey(), plan.getProviderStatus()));
      return ConfirmTossPaymentResponse.failedFrom(failedPayment);
    }

    // 8) 결제 저장 및 outbox 처리
    Payment after =
        paymentCommandService.confirmSync(
            ConfirmPaymentCommand.of(
                plan.getOrderId(), plan.getProductId(),
                plan.getIdempotencyKey(), plan.getProvider(),
                plan.getProviderPaymentKey(), plan.getCurrency(),
                plan.getAmount(), plan.getMethod(), plan.getApprovedAt(),
                plan.getProductQty(), plan.getRawReceipt()));

    // 9) 응답 반환
    return ConfirmTossPaymentResponse.of(
        after, plan.getOrderStatus(), plan.getReservationStatus());
  }
}
