package com.memecommerce.payment.app;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.app.plan.ConfirmPaymentPlan;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.app.support.ItemTargetSnapshot;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.app.PaymentCompensateApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.port.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.port.usecase.response.ConfirmTargetPaymentResponse;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmPaymentApplicationServiceImplV1 implements PaymentApplicationServiceV1 {
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String PROVIDER_STATUS_FAILED = "FAILED";

  private final ConfirmPaymentPolicy confirmPolicy;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCompensateApplicationServiceV1 paymentCompensateApplicationService;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;

  @Override
  public ConfirmOrderPaymentResponse confirmOrder(ConfirmOrderPaymentRequest request) {
    // 1) 주문 조회
    OrderSnapshot orderSnapshot = orderQueryOutboundPort.getById(request.getOrderId());

    // 2) 주문 대상 스냅샷 조회
    ItemTargetSnapshot itemTargetSnapshot =
        getTargetSnapshot(orderSnapshot.getTargetId(), orderSnapshot.getOrderType());

    // 3) Product 주문만 재고 예약 확인
    InventoryReservationSnapshot inventoryReservationSnapshot = null;
    if (itemTargetSnapshot.requiresInventoryReservation()) {
      inventoryReservationSnapshot =
          inventoryReservationQueryOutboundPort.get(
              GetInventoryReservationQuery.of(
                  orderSnapshot.getId(), orderSnapshot.getProductQty()));
    }

    // 4) PG 승인 요청
    ConfirmProviderResult providerConfirmResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.from(
                request, orderSnapshot.getTargetId(), orderSnapshot.getPrice(), 1L));

    try {
      // 5) 결제 확정 계획 검증 및 생성
      ConfirmPaymentPlan plan =
          confirmPolicy.plan(
              request,
              orderSnapshot,
              itemTargetSnapshot,
              inventoryReservationSnapshot,
              providerConfirmResult,
              request.getIdempotencyKey());

      // 6) 실패 결제 기록
      if (PROVIDER_STATUS_FAILED.equals(plan.getProviderStatus())) {
        Payment failedPayment =
            paymentCommandService.create(
                CreatePaymentCommand.of(
                    plan.getOrderId(), plan.getIdempotencyKey(),
                    plan.getTargetId(), plan.getPrice(),
                    plan.getProductQty(), plan.getProvider(),
                    plan.getProviderPaymentKey(), plan.getProviderStatus()));
        return ConfirmOrderPaymentResponse.failedFrom(failedPayment);
      }

      // 7) 결제 저장 및 outbox 처리
      Payment after =
          paymentCommandService.confirmSync(
              ConfirmPaymentCommand.of(
                  plan.getOrderId(), plan.getTargetId(),
                  plan.getIdempotencyKey(), plan.getProvider(),
                  plan.getProviderPaymentKey(), plan.getCurrency(),
                  plan.getAmount(), plan.getMethod(), plan.getApprovedAt(),
                  plan.getProductQty(), plan.getRawReceipt()));

      return ConfirmOrderPaymentResponse.of(
          after, plan.getOrderStatus(), plan.getReservationStatus());
    } catch (RuntimeException failure) {
      paymentCompensateApplicationService.compensateConfirmOrder(
          request, providerConfirmResult, failure);
      throw failure;
    }
  }

  @Override
  public ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request) {
    // 1) PG 승인 요청
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.of(
                request.getTargetId(),
                request.getItemTargetId(),
                request.getProviderCode(),
                request.getPaymentKey(),
                request.getIdempotencyKey(),
                request.getAmount(),
                request.getQuantity(),
                request.getCurrency()));

    try {
      // 2) PG 승인 결과 검증
      ValidationAssert.requireTrue(
          PROVIDER_STATUS_DONE.equalsIgnoreCase(providerResult.getProviderStatus()),
          "PG 결제가 완료되지 않았습니다.");
      ValidationAssert.requireTrue(
          request.getAmount().compareTo(BigDecimal.valueOf(providerResult.getAmount())) == 0,
          "PG 승인 금액과 요청 금액이 일치해야 합니다.");

      // 3) 대상 결제 저장
      Payment payment =
          paymentCommandService.createTarget(
              CreateTargetPaymentCommand.of(
                  request.getTargetType(),
                  request.getTargetId(),
                  request.getItemTargetId(),
                  request.getIdempotencyKey(),
                  request.getQuantity(),
                  providerResult.getProvider(),
                  BigDecimal.valueOf(providerResult.getAmount()),
                  providerResult.getCurrency(),
                  providerResult.getProviderPaymentKey(),
                  providerResult.getProviderStatus(),
                  providerResult.getMethod(),
                  providerResult.getApprovedAt(),
                  providerResult.getRawReceipt()));

      return ConfirmTargetPaymentResponse.of(
          payment,
          providerResult.getProviderStatus(),
          providerResult.getMethod(),
          providerResult.getApprovedAt(),
          providerResult.getRawReceipt());
    } catch (RuntimeException failure) {
      paymentCompensateApplicationService.compensateConfirmTarget(
          request, providerResult, failure);
      throw failure;
    }
  }

  private ItemTargetSnapshot getTargetSnapshot(String targetId, String type) {
    switch (type) {
      case "PRODUCT" -> {
        return ItemTargetSnapshot.productSnapshot(
            productQueryOutboundPort.getSnapshotById(targetId));
      }
      case "EMOJI" -> {
        return ItemTargetSnapshot.emojiPackSnapshot(
            emojiQueryOutboundPort.getSnapshotById(targetId));
      }
      case "MEME_EMOJI" -> {
        return ItemTargetSnapshot.memeEmojiPackSnapshot(
            memeEmojiQueryOutboundPort.getSnapshotById(targetId));
      }
      default -> throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }
  }
}
