package com.memecommerce.payment.app;

import com.memecommerce.inventory.port.event.export.command.ConfirmPaymentInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.contract.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.app.ConfirmPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.contract.usecase.response.ConfirmTargetPaymentResponse;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.promotion.port.export.service.PromotionOutboxOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PutPaymentConfirmedPromotionOutboxCommand;
import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.math.BigDecimal;
import java.util.function.Supplier;

public class ConfirmPaymentApplicationServiceImplV1 implements ConfirmPaymentApplicationServiceV1 {
  private final ConfirmPaymentPolicy confirmPolicy;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCompensateApplicationServiceImplV1 paymentCompensateApplicationService;

  private final ConfirmOrderPaymentApplicationServiceV1 orderConfirmApplicationService;

  // 외부 BC는 실제 사용 시점에 초기화하여 Lambda 초기화 비용을 줄인다.
  private final Supplier<OrderOutboundPortV1> orderOutboundPortSupplier;
  private final Supplier<PromotionOutboxOutboundPortV1> promotionOutboxOutboundPortSupplier;
  private final Supplier<InventoryOutboxOutboundPortV1> inventoryOutboxOutboundPortSupplier;
  private final Supplier<InventoryReservationEventOutboundPortV1>
      reservationOutboxOutboundPortSupplier;

  public ConfirmPaymentApplicationServiceImplV1(
      ConfirmPaymentPolicy confirmPolicy,
      PaymentCommandServiceV1 paymentCommandService,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      PaymentCompensateApplicationServiceImplV1 paymentCompensateApplicationService,
      Supplier<OrderOutboundPortV1> orderOutboundPortSupplier,
      Supplier<PromotionOutboxOutboundPortV1> promotionOutboxOutboundPortSupplier,
      Supplier<InventoryOutboxOutboundPortV1> inventoryOutboxOutboundPortSupplier,
      Supplier<InventoryReservationEventOutboundPortV1> reservationOutboxOutboundPortSupplier,
      ConfirmOrderPaymentApplicationServiceV1 orderConfirmApplicationService) {
    this.confirmPolicy = confirmPolicy;
    this.paymentCommandService = paymentCommandService;
    this.paymentProviderGatewayService = paymentProviderGatewayService;
    this.paymentCompensateApplicationService = paymentCompensateApplicationService;
    this.orderOutboundPortSupplier = orderOutboundPortSupplier;
    this.promotionOutboxOutboundPortSupplier = promotionOutboxOutboundPortSupplier;
    this.inventoryOutboxOutboundPortSupplier = inventoryOutboxOutboundPortSupplier;
    this.reservationOutboxOutboundPortSupplier = reservationOutboxOutboundPortSupplier;
    this.orderConfirmApplicationService = orderConfirmApplicationService;
  }

  @Override
  public ConfirmTargetPaymentResponse confirmTarget(ConfirmTargetPaymentRequest request) {
    // 1) 이미 구매한 CommerceCatalog 상품인지 확인
    validateNotPurchasedCatalogItem(request);

    // 2) PG 승인 요청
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
      // 3) PG 승인 결과 검증
      confirmPolicy.targetPlan(
          providerResult.getProviderStatus(), request.getAmount(), providerResult.getAmount());

      // 4) 결제 저장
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

      // 5) 결제 대상별 후속 처리를 요청한다.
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

  @Override
  public ConfirmOrderPaymentResponse confirmOrder(ConfirmOrderPaymentRequest request) {
    return orderConfirmApplicationService.confirmOrder(request);
  }

  private void validateNotPurchasedCatalogItem(ConfirmTargetPaymentRequest request) {
    PaymentItemTargetType targetType = PaymentItemTargetType.from(request.getTargetType());
    if (targetType == PaymentItemTargetType.ORDER) {
      throw new PaymentCustomException(PaymentExceptionCode.INVALID_TYPE);
    }
    if (targetType == PaymentItemTargetType.PROMOTION_REGISTRATION
        || targetType == PaymentItemTargetType.MEME_EMOJI_REGISTRATION) {
      return;
    }

    boolean alreadyPurchased =
        orderOutboundPortSupplier
            .get()
            .hasPurchasedCatalogItem(
                request.getSub(), request.getTargetItemId(), request.getTargetId());
    if (alreadyPurchased) {
      throw new PaymentCustomException(PaymentExceptionCode.ALREADY_PURCHASED_ITEM);
    }
  }

  private void requestTargetFollowUp(ConfirmTargetPaymentRequest request, Payment payment) {
    // 1) 결제 대상에 맞는 주문 상태와 후속 이벤트를 발행한다.
    switch (payment.getItemTargetType()) {
      case PRODUCT -> {
        publishOrderPaymentConfirmed(request, payment, "PAID");
        confirmProductInventory(request, payment);
      }
      case EMOJI, MEME_EMOJI -> publishOrderPaymentConfirmed(request, payment, "PAID");
      case MEME_EMOJI_REGISTRATION -> publishOrderPaymentConfirmed(request, payment, "COMPLETED");
      case PROMOTION_REGISTRATION -> {
        publishOrderPaymentConfirmed(request, payment, "PAID");
        promotionOutboxOutboundPortSupplier
            .get()
            .confirmPayment(
                PutPaymentConfirmedPromotionOutboxCommand.of(
                    payment.getTargetId(),
                    payment.getTargetItemId(),
                    payment.getSub(),
                    request.getIdempotencyKey(),
                    "FINALS_PENDING",
                    payment.getProductQty(),
                    payment.getId(),
                    payment.getPaymentKeyId(),
                    payment.getAmount().longValueExact()));
      }
      default -> {
        // 주문 전체 결제는 별도 ApplicationService에서 처리한다.
      }
    }
  }

  private void publishOrderPaymentConfirmed(
      ConfirmTargetPaymentRequest request, Payment payment, String nextStatus) {
    orderOutboundPortSupplier
        .get()
        .putPaymentConfirmedOutbox(
            PutPaymentConfirmedOrderOutboxCommand.of(
                payment.getTargetId(),
                payment.getTargetItemId(),
                payment.getSub(),
                request.getIdempotencyKey(),
                nextStatus,
                payment.getProductQty(),
                payment.getId(),
                payment.getPaymentKeyId(),
                payment.getAmount().longValueExact()));
  }

  private void confirmProductInventory(ConfirmTargetPaymentRequest request, Payment payment) {
    // 1) HELD 예약을 소비 상태로 전환한다.
    reservationOutboxOutboundPortSupplier
        .get()
        .confirm(
            ConfirmInventoryReservationEventCommand.of(
                payment.getTargetId(), request.getIdempotencyKey(), payment.getProductQty()));

    // 2) 예약 수량을 실제 재고에서 차감한다.
    inventoryOutboxOutboundPortSupplier
        .get()
        .confirmPayment(
            ConfirmPaymentInventoryEventCommand.of(
                payment.getTargetId(),
                payment.getTargetItemId(),
                payment.getSub(),
                request.getIdempotencyKey(),
                payment.getProductQty()));
  }
}
