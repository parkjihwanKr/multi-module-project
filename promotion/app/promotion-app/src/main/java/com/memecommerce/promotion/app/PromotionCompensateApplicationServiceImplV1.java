package com.memecommerce.promotion.app;

import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendPromotionCommand;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.RefundOrderProviderCommand;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.CompensatePromotionPaymentCommand;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCompensateApplicationServiceImplV1
    implements PromotionCompensateApplicationServiceV1 {
  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_STATUS_DONE = "DONE";

  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentOutboundPortV1 paymentOutboundPort;
  private final PromotionCommandServiceV1 promotionCommandService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public void confirmPaymentFailure(CompensatePromotionPaymentCommand command) {
    confirmPromotionActivationFailure(command);
  }

  @Override
  public void confirmPaymentStorageFailure(CompensatePromotionPaymentCommand command) {
    try {
      if (!PROVIDER_STATUS_DONE.equalsIgnoreCase(command.getProviderStatus())) return;

      String refundIdempotencyKey =
          processIdempotencyKey("REFUND_PROMOTION", command.getIdempotencyKey());

      refundProvider(command, refundIdempotencyKey);

      promotionCommandService.patch(
          PatchPromotionCommand.paymentFailed(command.getPromotionId()));

    } catch (Exception compensateFailure) {
      markCompensationRequiredAndNotify(command, compensateFailure);
    }
  }

  @Override
  public void confirmPromotionActivationFailure(CompensatePromotionPaymentCommand command) {
    try {
      if (!PROVIDER_STATUS_DONE.equalsIgnoreCase(command.getProviderStatus())) return;

      String refundIdempotencyKey =
          processIdempotencyKey("REFUND_PROMOTION", command.getIdempotencyKey());

      paymentOutboundPort.requestRefund(
          RequestRefundPaymentCommand.of(
              PAYMENT_TARGET_TYPE_PROMOTION,
              command.getPromotionId(),
              "Promotion payment post-confirm process failed",
              refundIdempotencyKey,
              command.getUserSub()));

      promotionCommandService.patch(
          PatchPromotionCommand.paymentFailed(command.getPromotionId()));

    } catch (Exception compensateFailure) {
      markCompensationRequiredAndNotify(command, compensateFailure);
    }
  }

  @Override
  public void confirmPostActivationFailure(CompensatePromotionPaymentCommand command) {
    markCompensationRequiredAndNotify(
        command,
        new IllegalStateException(command.getFailureReason()));
  }

  private void refundProvider(
      CompensatePromotionPaymentCommand command,
      String refundIdempotencyKey) {
    paymentProviderGatewayService.refund(
        RefundOrderProviderCommand.builder()
            .orderId(command.getPromotionId())
            .paymentKey(providerPaymentKey(command))
            .cancelReason(command.getFailureReason())
            .provider(command.getProvider())
            .cancelAmount(BigDecimal.valueOf(command.getAmount()))
            .taxFreeAmount(null)
            .idempotencyKey(refundIdempotencyKey)
            .build());
  }

  private String providerPaymentKey(CompensatePromotionPaymentCommand command) {
    return command.getProviderPaymentKey() == null || command.getProviderPaymentKey().isBlank()
        ? command.getPaymentKey()
        : command.getProviderPaymentKey();
  }

  private void markCompensationRequiredAndNotify(
      CompensatePromotionPaymentCommand command,
      Exception compensateFailure) {
    Promotion failurePromotion =
        promotionCommandService.patch(
            PatchPromotionCommand.paymentCompensationRequired(
                command.getPromotionId(),
                compensateFailure.getMessage()));

    UserIdentitySnapshot adminSnapshot = userQueryOutboundPort.getAdmin();
    notificationCommandOutboundPort.sendPromotionPaymentFailure(
        sendPromotionCommand(adminSnapshot, failurePromotion, command, compensateFailure));

    throw new PromotionCustomException(
        PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
        "Promotion payment compensation failed. Manual recovery is required.");
  }

  private SendPromotionCommand sendPromotionCommand(
      UserIdentitySnapshot adminSnapshot,
      Promotion failurePromotion,
      CompensatePromotionPaymentCommand command,
      Exception compensateFailure) {
    return SendPromotionCommand.paymentCompensationRequired(
        adminSnapshot.getSub(),
        failurePromotion.getId(),
        command.getTargetType(),
        command.getTargetId(),
        compensateFailure.getMessage());
  }

  private static String processIdempotencyKey(String processName, String clientIdempotencyKey) {
    return processName + ":" + clientIdempotencyKey;
  }
}
