package com.memecommerce.order.app;

import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendOrderCommand;
import com.memecommerce.order.app.plan.ConfirmOrderPaymentPlan;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.app.support.OrderConfirmedPaymentCompletionService;
import com.memecommerce.order.app.support.OrderPaymentTargetReader;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.order.port.app.OrderCompensateApplicationServiceV1;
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
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmOrderPaymentApplicationServiceImplV1
    implements ConfirmOrderPaymentApplicationServiceV1 {

  private static final String PROVIDER_STATUS_FAILED = "FAILED";
  private static final String KRW = "KRW";
  private static final String PG_PAYMENT_CONFIRM_FAILED = "PG payment confirm failed.";

  private final OrderQueryServiceV1 queryService;
  private final OrderCommandServiceV1 commandService;
  private final OrderPaymentTargetReader targetReader;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final OrderCompensateApplicationServiceV1 orderCompensateApplicationServiceV1;
  private final OrderPolicies policies;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final OrderConfirmedPaymentCompletionService confirmedPaymentCompletionService;

  @Override
  public ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request) {
    // 1) 결제 확정 대상 조회
    Order order = queryService.getByIdemKey(request.getIdempotencyKey());

    // 2) Product/Emoji/MemeEmoji를 총괄하는 아이템 스냅샷 조회
    ItemTargetSnapshot itemTargetSnapshot = targetReader.getTargetSnapshot(order);

    // 3) order.getOrderType == PRODUCT면, 재고 예약 스냅샷 조회
    InventoryReservationSnapshot inventoryReservationSnapshot =
        targetReader.getInventoryReservationSnapshot(order, itemTargetSnapshot);

    // 4) 주문에 대한 결제가 존재하는지 확인
    PaymentSnapshot paymentSnapshot = paymentQueryOutboundPort.getByOrderId(order.getId());

    ConfirmOrderPaymentPlan plan;
    PaymentSnapshot succeededPaymentSnapshot;

    try {
      // 2) PG 승인 및 결제 확정 계획 생성
      ConfirmProviderResult providerConfirmResult =
          paymentProviderGatewayService.confirmAndApply(
              ConfirmApplyProviderCommand.of(
                  order.getId(),
                  order.getTargetId(),
                  paymentSnapshot.getProvider(),
                  paymentSnapshot.getPaymentKey(),
                  order.getIdempotencyKey(),
                  order.getPrice(),
                  productQty(order, inventoryReservationSnapshot),
                  KRW));

      plan = policies.planConfirmPayment(
          order, itemTargetSnapshot, inventoryReservationSnapshot,
          paymentSnapshot, providerConfirmResult);

      // 3) PG 승인 실패는 Payment 실패 기록과 주문 실패 보상 요청만 남긴다.
      if (PROVIDER_STATUS_FAILED.equals(plan.getProviderStatus())) {
        return handleProviderFailed(order, plan);
      }

      // 4) PG 승인 성공 결과를 Payment에 확정 저장한다.
      succeededPaymentSnapshot =
          paymentCommandOutboundPort.confirmSync(
              ConfirmPaymentCommand.of(
                  plan.getOrderId(),
                  plan.getTargetId(),
                  plan.getIdempotencyKey(),
                  plan.getProvider(),
                  plan.getProviderPaymentKey(),
                  plan.getCurrency(),
                  plan.getAmount(),
                  plan.getMethod(),
                  plan.getApprovedAt(),
                  plan.getProductQty(),
                  plan.getRawReceipt()));

      // 5) 결제 이후 후속 처리는 OrderOutbox를 먼저 남긴다.
      commandService.putPaymentConfirmedOutbox(
          PutPaymentConfirmedOrderOutboxCommand.of(
              plan.getOrderId(),
              plan.getTargetId(),
              order.getOrderedSub(),
              plan.getIdempotencyKey(),
              plan.getProductQty(),
              succeededPaymentSnapshot.getId(),
              succeededPaymentSnapshot.getPaymentKey(),
              succeededPaymentSnapshot.getAmount()));

    } catch (Exception failure) {
      // 6) Outbox 기록 전 실패만 동기 보상 요청 대상이다.
      requestConfirmFailureCompensation(order, failure.getMessage(), failure);
      sendPaymentFailureNotification(order, failure.getMessage(), failure);
      throw failure;
    }

    // 7) Outbox 기록 이후 실패는 consumer 재처리 대상으로 둔다.
    Order paidOrder = confirmedPaymentCompletionService.completePayment(order.getId());

    return ConfirmOrderPaymentResponse.paymentSucceed(
        succeededPaymentSnapshot.getTargetId(),
        succeededPaymentSnapshot.getId(),
        succeededPaymentSnapshot.getStatus(),
        succeededPaymentSnapshot.getProviderStatus(),
        paidOrder.getStatus().getCode(),
        plan.getReservationStatus(),
        succeededPaymentSnapshot.getAmount());
  }

  private ConfirmOrderPaymentResponse handleProviderFailed(
      Order order, ConfirmOrderPaymentPlan plan) {
    PaymentSnapshot failedPaymentSnapshot =
        paymentCommandOutboundPort.create(
            CreatePaymentCommand.of(
                plan.getOrderId(),
                plan.getIdempotencyKey(),
                plan.getTargetId(),
                plan.getPrice(),
                plan.getProductQty(),
                plan.getProvider(),
                plan.getProviderPaymentKey(),
                plan.getProviderStatus()));

    requestConfirmFailureCompensation(order, PG_PAYMENT_CONFIRM_FAILED);
    sendPaymentFailureNotification(order, PG_PAYMENT_CONFIRM_FAILED);

    return ConfirmOrderPaymentResponse.paymentFailed(
        failedPaymentSnapshot.getTargetId(),
        failedPaymentSnapshot.getId(),
        failedPaymentSnapshot.getStatus(),
        failedPaymentSnapshot.getProviderStatus(),
        plan.getOrderStatus(),
        plan.getReservationStatus(),
        failedPaymentSnapshot.getAmount());
  }

  private long productQty(
      Order order,
      InventoryReservationSnapshot inventoryReservationSnapshot) {
    if (inventoryReservationSnapshot == null) {
      return order.getQuantity();
    }
    return inventoryReservationSnapshot.getReservedQty();
  }

  private void requestConfirmFailureCompensation(Order order, String failureReason) {
    orderCompensateApplicationServiceV1.confirmFailure(
        ConfirmPaymentFailureCompensationCommand.of(
            order.getId(),
            order.getIdempotencyKey(),
            order.getTargetId(),
            order.getOrderedSub(),
            failureReason));
  }

  private void requestConfirmFailureCompensation(
      Order order,
      String failureReason,
      Exception failure) {
    try {
      requestConfirmFailureCompensation(order, failureReason);
    } catch (Exception compensateFailure) {
      failure.addSuppressed(compensateFailure);
    }
  }

  private void sendPaymentFailureNotification(Order order, String failureReason) {
    notificationCommandOutboundPort.sendOrderPaymentFailure(
        SendOrderCommand.paymentFailure(
            order.getOrderedSub(),
            order.getId(),
            order.getTargetId(),
            failureReason));
  }

  private void sendPaymentFailureNotification(
      Order order,
      String failureReason,
      Exception failure) {
    try {
      sendPaymentFailureNotification(order, failureReason);
    } catch (Exception notificationFailure) {
      failure.addSuppressed(notificationFailure);
    }
  }
}
