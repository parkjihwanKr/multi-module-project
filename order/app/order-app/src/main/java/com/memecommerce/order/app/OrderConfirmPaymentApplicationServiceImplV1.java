package com.memecommerce.order.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendOrderCommand;
import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.policy.confirm.ConfirmOrderPaymentPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.port.app.OrderConfirmPaymentApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.command.ConfirmPaymentFailureCompensationCommand;
import com.memecommerce.order.port.usecase.outbox.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.order.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderConfirmPaymentApplicationServiceImplV1
    implements OrderConfirmPaymentApplicationServiceV1 {

  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  private final OrderQueryServiceV1 queryService;
  private final OrderCommandServiceV1 commandService;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final OrderCompensateApplicationServiceV1 orderCompensateApplicationServiceV1;
  private final ConfirmOrderPaymentPolicyV1 confirmOrderPaymentPolicy;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request) {
    // 1) 주문 검증 및 조회
    Order order = queryService.getByIdemKey(request.getIdempotencyKey());

    // 2) 상품 판매 상태 조회
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(order.getProductId());

    // 3) 재고 예약 확인
    InventoryReservationSnapshot inventoryReservationSnapshot =
        inventoryReservationQueryOutboundPort.find(
            GetInventoryReservationQuery.of(order.getId(), order.getQuantity()));

    // 4) 결제 대기 내역 조회
    PaymentSnapshot paymentSnapshot =
        paymentQueryOutboundPort.getByOrderId(order.getId());

    // 5) PG 결제 승인 요청
    ConfirmProviderResult providerConfirmResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.of(
                order.getId(),
                order.getProductId(),
                paymentSnapshot.getProvider(),
                paymentSnapshot.getPaymentKey(),
                order.getIdempotencyKey(),
                order.getPrice(),
                inventoryReservationSnapshot.getReservedQty(),
                "KRW"));

    try {
      // 6) 결제 확정 계획 검증 및 생성
      ConfirmOrderPaymentPlan plan =
          confirmOrderPaymentPolicy.plan(
              order,
              productSnapshot,
              inventoryReservationSnapshot,
              paymentSnapshot,
              providerConfirmResult);

      // 7) PG 결제 실패 결과라면 실패 결제 기록 후 종료
      if (PROVIDER_STATUS_FAILED.equals(plan.getProviderStatus())) {
        PaymentSnapshot failedPaymentSnapshot =
            paymentCommandOutboundPort.create(
                CreatePaymentCommand.of(
                    plan.getOrderId(),
                    plan.getIdempotencyKey(),
                    plan.getProductId(),
                    plan.getPrice(),
                    plan.getProductQty(),
                    plan.getProvider(),
                    plan.getProviderPaymentKey(),
                    plan.getProviderStatus()));

        return ConfirmOrderPaymentResponse.paymentFailed(
            failedPaymentSnapshot.getTargetId(),
            failedPaymentSnapshot.getId(),
            failedPaymentSnapshot.getStatus(),
            failedPaymentSnapshot.getProviderStatus(),
            plan.getOrderStatus(),
            plan.getReservationStatus(),
            failedPaymentSnapshot.getAmount());
      }

      // 8) Payment 결제 확정 저장
      PaymentSnapshot succeededPaymentSnapshot =
          paymentCommandOutboundPort.confirmSync(
              ConfirmPaymentCommand.of(
                  plan.getOrderId(),
                  plan.getProductId(),
                  plan.getIdempotencyKey(),
                  plan.getProvider(),
                  plan.getProviderPaymentKey(),
                  plan.getCurrency(),
                  plan.getAmount(),
                  plan.getMethod(),
                  plan.getApprovedAt(),
                  plan.getProductQty(),
                  plan.getRawReceipt()));

      // 9) 결제 성공 후속 처리를 위한 OrderOutbox 저장 - 아직 미구현
      commandService.putPaymentConfirmedOutbox(
          PutPaymentConfirmedOrderOutboxCommand.of(
              plan.getOrderId(),
              plan.getProductId(),
              order.getOrderedSub(),
              plan.getIdempotencyKey(),
              plan.getProductQty(),
              succeededPaymentSnapshot.getId(),
              succeededPaymentSnapshot.getPaymentKey(),
              succeededPaymentSnapshot.getAmount()));

      // 10) 결제 확정 응답 반환
      return ConfirmOrderPaymentResponse.paymentSucceed(
          succeededPaymentSnapshot.getTargetId(),
          succeededPaymentSnapshot.getId(),
          succeededPaymentSnapshot.getStatus(),
          succeededPaymentSnapshot.getProviderStatus(),
          plan.getOrderStatus(),
          plan.getReservationStatus(),
          succeededPaymentSnapshot.getAmount());

    } catch (Exception failure) {
      // 11) PG 결제 승인 이후 내부 프로세스 실패 보상 처리
      try {
        orderCompensateApplicationServiceV1.confirmFailure(
            ConfirmPaymentFailureCompensationCommand.of(
                order.getId(),
                order.getIdempotencyKey(),
                order.getProductId(),
                order.getOrderedSub(),
                failure.getMessage()));
      } catch (Exception compensateFailure) {
        failure.addSuppressed(compensateFailure);
      }

      // 12) 결제 실패 알림 전송
      try {
        notificationCommandOutboundPort.sendOrderPaymentFailure(
            SendOrderCommand.paymentFailure(
                order.getOrderedSub(),
                order.getId(),
                order.getProductId(),
                failure.getMessage()));
      } catch (Exception notificationFailure) {
        failure.addSuppressed(notificationFailure);
      }

      // 13) 원래 실패 원인을 유지하여 상위로 전달
      throw failure;
    }
  }
}