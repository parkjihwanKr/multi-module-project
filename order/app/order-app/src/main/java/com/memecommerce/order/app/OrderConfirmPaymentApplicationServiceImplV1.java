package com.memecommerce.order.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendOrderCommand;
import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.policy.confirm.ConfirmOrderPaymentPolicyV1;
import com.memecommerce.order.app.support.OrderConfirmedPaymentCompletionService;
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
  private static final String KRW = "KRW";
  private static final String PG_PAYMENT_CONFIRM_FAILED = "PG payment confirm failed.";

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
  private final OrderConfirmedPaymentCompletionService confirmedPaymentCompletionService;

  @Override
  public ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request) {
    // 1) 멱등키 기준으로 결제 확정 대상 주문을 조회한다. - orderId로의 조회는 정확한 상태 검증 불가
    Order order = queryService.getByIdemKey(request.getIdempotencyKey());

    // 2) 주문 상품이 현재 판매 가능한 상태인지 상품 스냅샷을 조회한다.
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(order.getProductId());

    // 3) 주문에 연결된 재고 예약 스냅샷을 조회한다.
    InventoryReservationSnapshot inventoryReservationSnapshot =
        inventoryReservationQueryOutboundPort.get(
            GetInventoryReservationQuery.of(order.getId(), order.getQuantity()));

    // 4) 주문에 연결된 결제 스냅샷을 조회한다.
    PaymentSnapshot paymentSnapshot = paymentQueryOutboundPort.getByOrderId(order.getId());

    // 5) 결제 확정 Outbox 생성 여부를 기록해 실패 보상 범위를 구분한다.
    boolean paymentConfirmedOutboxRequested = false;

    try {
      // 6) 외부 PG 결제 승인 요청을 수행하고 승인 결과를 수신한다.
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
                  KRW));

      // 7) 주문/상품/예약/결제/PG 결과를 기준으로 결제 확정 처리 계획을 생성한다.
      ConfirmOrderPaymentPlan plan =
          confirmOrderPaymentPolicy.plan(
              order,
              productSnapshot,
              inventoryReservationSnapshot,
              paymentSnapshot,
              providerConfirmResult);

      if (PROVIDER_STATUS_FAILED.equals(plan.getProviderStatus())) {
        // 8) PG 승인 실패 상태를 Payment 도메인에 실패 결제로 기록한다.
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

        // 9) PG 승인 실패에 대한 주문 보상 처리를 요청한다.
        requestConfirmFailureCompensation(order, PG_PAYMENT_CONFIRM_FAILED);

        // 10) PG 승인 실패 알림을 발송한다.
        sendPaymentFailureNotification(order, PG_PAYMENT_CONFIRM_FAILED);

        // 11) 결제 실패 응답을 반환한다.
        return ConfirmOrderPaymentResponse.paymentFailed(
            failedPaymentSnapshot.getTargetId(),
            failedPaymentSnapshot.getId(),
            failedPaymentSnapshot.getStatus(),
            failedPaymentSnapshot.getProviderStatus(),
            plan.getOrderStatus(),
            plan.getReservationStatus(),
            failedPaymentSnapshot.getAmount());
      }

      // 12) PG 승인 성공 결과를 Payment 도메인에 확정 결제로 반영한다.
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

      // 13) 결제 확정 이후 재고 예약 해제/재고 차감/품절 처리/주문 PAID 전이를 재시도할 OrderOutbox를 생성한다.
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

      // 14) Outbox 생성 이후에는 비동기 후속 처리 책임이 넘어갔음을 표시한다.
      paymentConfirmedOutboxRequested = true;

      // 15) 결제 확정 후속 처리를 동기로 먼저 수행한다.
      Order paidOrder = confirmedPaymentCompletionService.completePayment(order.getId());

      // 16) 결제 성공 응답을 반환한다.
      return ConfirmOrderPaymentResponse.paymentSucceed(
          succeededPaymentSnapshot.getTargetId(),
          succeededPaymentSnapshot.getId(),
          succeededPaymentSnapshot.getStatus(),
          succeededPaymentSnapshot.getProviderStatus(),
          paidOrder.getStatus().getCode(),
          plan.getReservationStatus(),
          succeededPaymentSnapshot.getAmount());

    } catch (Exception failure) {
      // 17) 결제 확정 Outbox가 이미 생성되었다면 후속 보상은 Outbox 처리 흐름에 맡기고 원본 예외를 전파한다.
      if (paymentConfirmedOutboxRequested) throw failure;

      // 18) Outbox 생성 전 실패는 주문 보상 처리를 요청한다.
      requestConfirmFailureCompensation(order, failure.getMessage(), failure);

      // 19) 결제 실패 알림을 발송한다.
      sendPaymentFailureNotification(order, failure.getMessage(), failure);

      // 20) 원본 실패 예외를 전파한다.
      throw failure;
    }
  }

  private void requestConfirmFailureCompensation(Order order, String failureReason) {
    // 1) 결제 확정 실패에 대한 주문 보상 Command를 생성해 보상 ApplicationService에 위임한다.
    orderCompensateApplicationServiceV1.confirmFailure(
        ConfirmPaymentFailureCompensationCommand.of(
            order.getId(),
            order.getIdempotencyKey(),
            order.getProductId(),
            order.getOrderedSub(),
            failureReason));
  }

  private void requestConfirmFailureCompensation(
      Order order,
      String failureReason,
      Exception failure) {
    try {
      // 1) 결제 확정 실패 보상 처리를 요청한다.
      requestConfirmFailureCompensation(order, failureReason);

    } catch (Exception compensateFailure) {
      // 2) 보상 처리 실패는 원본 예외에 suppressed로 추가해 원인을 보존한다.
      failure.addSuppressed(compensateFailure);
    }
  }

  private void sendPaymentFailureNotification(Order order, String failureReason) {
    // 1) 주문 결제 실패 알림 Command를 생성해 Notification 도메인에 위임한다.
    notificationCommandOutboundPort.sendOrderPaymentFailure(
        SendOrderCommand.paymentFailure(
            order.getOrderedSub(),
            order.getId(),
            order.getProductId(),
            failureReason));
  }

  private void sendPaymentFailureNotification(
      Order order,
      String failureReason,
      Exception failure) {
    try {
      // 1) 주문 결제 실패 알림을 발송한다.
      sendPaymentFailureNotification(order, failureReason);

    } catch (Exception notificationFailure) {
      // 2) 알림 발송 실패는 원본 예외에 suppressed로 추가해 원인을 보존한다.
      failure.addSuppressed(notificationFailure);
    }
  }
}
