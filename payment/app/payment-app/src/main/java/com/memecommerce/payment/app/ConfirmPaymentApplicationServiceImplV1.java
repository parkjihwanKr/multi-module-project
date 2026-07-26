package com.memecommerce.payment.app;

import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateEmojiEntitlementOutboxCommand;
import com.memecommerce.inventory.port.event.export.command.ConfirmPaymentInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.contract.app.ConfirmPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.promotion.port.export.service.PromotionOutboxOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PutPaymentConfirmedPromotionOutboxCommand;
import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommere.memeemoji.entitlement.port.event.export.service.MemeEmojiEntitlementOutboundPortV1;
import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateMemeEmojiEntitlementOutboxCommand;
import java.math.BigDecimal;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmPaymentApplicationServiceImplV1 implements ConfirmPaymentApplicationServiceV1 {
  private final ConfirmPaymentPolicy confirmPolicy;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCompensateApplicationServiceImplV1 paymentCompensateApplicationService;

  // Lambda Handler 초기화 시, 참조만 가지고 있기 때문에, cold start를 늦출 수 있음.
  private final Supplier<OrderOutboundPortV1> orderEventOutboundPortProvider;
  private final Supplier<PromotionOutboxOutboundPortV1> promotionOutboxOutboundProvider;
  private final Supplier<InventoryOutboxOutboundPortV1> inventoryEventOutboundPortProvider;
  private final Supplier<InventoryReservationEventOutboundPortV1> reservationEventOutboundPortProvider;
  private final Supplier<EmojiEntitlementCommandOutboundPortV1> emojiEntitlementEventOutboundPortProvider;
  private final Supplier<MemeEmojiEntitlementOutboundPortV1> memeEmojiEntitlementEventOutboundPortProvider;

  @Override
  public ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request) {
    // 1) PG 승인 요청
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.of(
                request.getTargetId(),
                request.getTargetItemId(),
                request.getProviderCode(),
                request.getPaymentKey(),
                request.getIdempotencyKey(),
                request.getAmount(),
                request.getQuantity(),
                request.getCurrency()));

    try {
      // 2) PG 승인 결과 검증
      confirmPolicy.targetPlan(
          providerResult.getProviderStatus(), request.getAmount(), providerResult.getAmount());

      // 3) 결제 저장
      Payment payment =
          paymentCommandService.createTarget(
              CreateTargetPaymentCommand.of(
                  request.getTargetType(),
                  request.getTargetId(),
                  request.getTargetItemId(),
                  request.getSub(),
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

      requestTargetFollowUp(request, payment);

      return ConfirmTargetPaymentResponse.of(
          payment.getId(),
          payment.getItemTargetType() == null ? null : payment.getItemTargetType().getCode(),
          payment.getTargetId(),
          payment.getTargetItemId(),
          payment.getPaymentIntentId(),
          payment.getAmount(),
          payment.getCurrency(),
          payment.getProvider() == null ? null : payment.getProvider().getCode(),
          payment.getPaymentKeyId(),
          providerResult.getProviderStatus(),
          providerResult.getMethod(),
          providerResult.getApprovedAt(),
          providerResult.getRawReceipt(),
          payment.getStatus() == null ? null : payment.getStatus().getCode());
    } catch (RuntimeException failure) {
      paymentCompensateApplicationService.compensateConfirmTarget(request, providerResult, failure);
      throw failure;
    }
  }

  private void requestTargetFollowUp(ConfirmTargetPaymentRequest request, Payment payment) {
    PaymentItemTargetType targetType = payment.getItemTargetType();
    if (targetType == PaymentItemTargetType.PRODUCT) {
      orderEventOutboundPortProvider.get().putPaymentConfirmedOutbox(
          PutPaymentConfirmedOrderOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getSub(),
              request.getIdempotencyKey(),
              "PAID",
              payment.getProductQty(),
              payment.getId(),
              payment.getPaymentKeyId(),
              payment.getAmount().longValueExact()));

      // 1) HELD 예약을 소비 상태로 전환
      reservationEventOutboundPortProvider.get().confirm(
          ConfirmInventoryReservationEventCommand.of(
              payment.getTargetId(),
              request.getIdempotencyKey(),
              payment.getProductQty()));

      // 2) 예약된 수량을 실제 재고에서 차감
      inventoryEventOutboundPortProvider.get().confirmPayment(
          ConfirmPaymentInventoryEventCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getSub(),
              request.getIdempotencyKey(),
              payment.getProductQty()));
      return;
    }

    if (targetType == PaymentItemTargetType.EMOJI) {
      orderEventOutboundPortProvider.get().putPaymentConfirmedOutbox(
          PutPaymentConfirmedOrderOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getSub(),
              request.getIdempotencyKey(),
              "COMPLETED",
              payment.getProductQty(),
              payment.getId(),
              payment.getPaymentKeyId(),
              payment.getAmount().longValueExact()));

      emojiEntitlementEventOutboundPortProvider.get().createOutbox(
          CreateEmojiEntitlementOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getId(),
              payment.getSub(),
              request.getIdempotencyKey()));
      return;
    }

    if (targetType == PaymentItemTargetType.MEME_EMOJI) {
      orderEventOutboundPortProvider.get().putPaymentConfirmedOutbox(
          PutPaymentConfirmedOrderOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getSub(),
              request.getIdempotencyKey(),
              "COMPLETED",
              payment.getProductQty(),
              payment.getId(),
              payment.getPaymentKeyId(),
              payment.getAmount().longValueExact()));

      memeEmojiEntitlementEventOutboundPortProvider.get().createOutbox(
          CreateMemeEmojiEntitlementOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getId(),
              payment.getSub(),
              request.getIdempotencyKey()));
    }
    if (targetType == PaymentItemTargetType.PROMOTION) {
      orderEventOutboundPortProvider.get().putPaymentConfirmedOutbox(
          PutPaymentConfirmedOrderOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getSub(),
              request.getIdempotencyKey(),
              "PAID",
              payment.getProductQty(),
              payment.getId(),
              payment.getPaymentKeyId(),
              payment.getAmount().longValueExact()));

      promotionOutboxOutboundProvider.get().confirmPayment(
          PutPaymentConfirmedPromotionOutboxCommand.of(
              payment.getTargetId(),
              payment.getTargetItemId(),
              payment.getSub(),
              request.getIdempotencyKey(),
              "SCHEDULED",
              payment.getProductQty(),
              payment.getId(),
              payment.getPaymentKeyId(),
              payment.getAmount().longValueExact())
      );
    }
  }
}
