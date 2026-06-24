package com.memecommerce.promotion.app;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.ConfirmPromotionPaymentApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionSchedulerServiceV1;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.port.usecase.command.CompensatePromotionPaymentCommand;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmPromotionPaymentApplicationServiceImplV1
    implements ConfirmPromotionPaymentApplicationServiceV1 {

  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_TOSS = "TOSS";
  private static final String PROVIDER_STATUS_DONE = "DONE";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;
  private final PromotionCompensateApplicationServiceV1 compensateApplicationService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PromotionTargetResolver targetResolver;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final PromotionSchedulerServiceV1 schedulerService;

  @Override
  public PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request) {
    // 1) Promotion 조회 및 결제 가능 여부 검증
    Promotion before = queryService.getById(request.getId());
    policies.validateConfirmPayment(before, request);

    // 2) PG 승인 요청
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(confirmProviderCommand(before, request));
    validateProviderResult(before, providerResult);

    // 3) Payment 저장
    PaymentSnapshot paymentSnapshot;
    try {
      paymentSnapshot =
          paymentCommandOutboundPort.createTarget(
              createTargetPaymentCommand(before, request, providerResult));
    } catch (RuntimeException failure) {
      compensatePaymentStorageFailure(before, request, providerResult, failure);
      throw failure;
    }

    // 4) Promotion 결제 완료 상태 반영
    Promotion after;
    try {
      after = commandService.patch(PatchPromotionCommand.paymentCompleted(before));
    } catch (RuntimeException failure) {
      compensatePromotionActivationFailure(before, request, providerResult, paymentSnapshot, failure);
      throw failure;
    }

    try {
      // 5) 관리자/판매자/대상 정보 조회
      UserIdentitySnapshot adminIdentitySnapshot = userQueryOutboundPort.getAdmin();
      UserIdentitySnapshot seller = userQueryOutboundPort.getSeller(before.getUserSub());
      PromotionTargetSnapshot target =
          targetResolver.get(before.getTargetType(), before.getTargetId());

      // 6) 관리자 알림 및 스케줄 등록
      notificationCommandOutboundPort.sendPromotionDraft(
          SendPromotionDraftCommand.of(
              adminIdentitySnapshot.getSub(),
              after.getId(),
              target.getType().getCode(),
              target.getId(),
              target.getName(),
              seller.getNickname()));

      schedulerService.schedule(after);

      return PatchPromotionResponse.from(after);
    } catch (RuntimeException failure) {
      compensatePostActivationFailure(before, request, providerResult, paymentSnapshot, failure);
      throw failure;
    }
  }

  private ConfirmApplyProviderCommand confirmProviderCommand(
      Promotion before, ConfirmPromotionPaymentRequest request) {
    return ConfirmApplyProviderCommand.of(
        before.getId(),
        before.getTargetId(),
        PROVIDER_TOSS,
        request.getPaymentKey(),
        request.getIdempotencyKey(),
        before.getPromotionFee(),
        1L,
        request.getCurrency());
  }

  private void validateProviderResult(Promotion before, ConfirmProviderResult providerResult) {
    ValidationAssert.requireTrue(
        PROVIDER_STATUS_DONE.equalsIgnoreCase(providerResult.getProviderStatus()),
        "PG 결제가 완료되지 않았습니다.");
    ValidationAssert.requireTrue(
        before.getPromotionFee().compareTo(BigDecimal.valueOf(providerResult.getAmount())) == 0,
        "PG 승인 금액과 요청 금액이 일치해야 합니다.");
  }

  private CreateTargetPaymentCommand createTargetPaymentCommand(
      Promotion before,
      ConfirmPromotionPaymentRequest request,
      ConfirmProviderResult providerResult) {
    return CreateTargetPaymentCommand.of(
        PAYMENT_TARGET_TYPE_PROMOTION,
        before.getId(),
        before.getTargetId(),
        request.getIdempotencyKey(),
        1L,
        providerResult.getProvider(),
        BigDecimal.valueOf(providerResult.getAmount()),
        providerResult.getCurrency(),
        providerResult.getProviderPaymentKey(),
        providerResult.getProviderStatus(),
        providerResult.getMethod(),
        providerResult.getApprovedAt(),
        providerResult.getRawReceipt());
  }

  private void compensatePaymentStorageFailure(
      Promotion before,
      ConfirmPromotionPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure) {
    runCompensation(
        failure,
        () ->
            compensateApplicationService.confirmPaymentStorageFailure(
                compensateCommand(before, request, providerResult, failure)));
  }

  private void compensatePromotionActivationFailure(
      Promotion before,
      ConfirmPromotionPaymentRequest request,
      ConfirmProviderResult providerResult,
      PaymentSnapshot paymentSnapshot,
      RuntimeException failure) {
    runCompensation(
        failure,
        () ->
            compensateApplicationService.confirmPromotionActivationFailure(
                compensateCommand(before, request, providerResult, paymentSnapshot, failure)));
  }

  private void compensatePostActivationFailure(
      Promotion before,
      ConfirmPromotionPaymentRequest request,
      ConfirmProviderResult providerResult,
      PaymentSnapshot paymentSnapshot,
      RuntimeException failure) {
    runCompensation(
        failure,
        () ->
            compensateApplicationService.confirmPostActivationFailure(
                compensateCommand(before, request, providerResult, paymentSnapshot, failure)));
  }

  private CompensatePromotionPaymentCommand compensateCommand(
      Promotion before,
      ConfirmPromotionPaymentRequest request,
      ConfirmProviderResult providerResult,
      RuntimeException failure) {
    return compensateCommand(before, request, providerResult, null, failure);
  }

  private CompensatePromotionPaymentCommand compensateCommand(
      Promotion before,
      ConfirmPromotionPaymentRequest request,
      ConfirmProviderResult providerResult,
      PaymentSnapshot paymentSnapshot,
      RuntimeException failure) {
    return CompensatePromotionPaymentCommand.from(
        before,
        request,
        paymentSnapshot == null ? providerResult.getProvider() : paymentSnapshot.getProvider(),
        providerResult.getProviderPaymentKey(),
        providerResult.getProviderStatus(),
        providerResult.getAmount(),
        failure);
  }

  private void runCompensation(RuntimeException originalFailure, Runnable compensation) {
    try {
      compensation.run();
    } catch (RuntimeException compensationFailure) {
      originalFailure.addSuppressed(compensationFailure);
    }
  }
}
