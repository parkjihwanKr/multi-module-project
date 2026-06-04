package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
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
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmPromotionPaymentApplicationServiceImplV1 implements
    ConfirmPromotionPaymentApplicationServiceV1 {
  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_STATUS_DONE = "DONE";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;
  private final PromotionCompensateApplicationServiceV1 compensateApplicationService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PromotionTargetResolver targetResolver;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final PromotionSchedulerServiceV1 schedulerService;

  @Override
  public PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request) {
    // 1) 결제 확정 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 2) Promotion 결제 확정 정책 검증
    policies.validateConfirmPayment(before, request);

    // 3) 외부 결제 Provider 승인 요청
    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            confirmApplyProviderCommand(before, request));

    try {
      // 4) Provider 결제 완료 상태 검증
      if (!PROVIDER_STATUS_DONE.equalsIgnoreCase(providerResult.getProviderStatus())) {
        throw new PromotionCustomException(
            PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
            "Promotion payment is not completed by provider.");
      }

      // 5) Promotion 대상 결제 내역 저장
      paymentCommandOutboundPort.createTarget(
          createTargetPaymentCommand(before, request, providerResult));

      // 6) Promotion 결제 완료 상태로 변경
      Promotion after = commandService.patch(PatchPromotionCommand.paymentCompleted(before));

      // 7) 관리자 식별 정보 조회
      UserIdentitySnapshot adminIdentitySnapshot = userQueryOutboundPort.getAdmin();

      // 8) 판매자 식별 정보 조회
      UserIdentitySnapshot seller = userQueryOutboundPort.getSeller(before.getUserSub());

      // 9) 알림에 사용할 상품 스냅샷 조회
      PromotionTargetSnapshot target =
          targetResolver.get(before.getTargetType(), before.getTargetId());

      // 10) 관리자에게 프로모션 심사 요청 알림 발송
      notificationCommandOutboundPort.sendPromotionDraft(
          SendPromotionDraftCommand.of(
              adminIdentitySnapshot.getSub(),
              after.getId(),
              target.getType().getCode(),
              target.getId(),
              target.getName(),
              seller.getNickname()));

      schedulerService.schedule(after);

      // 11) 결제 확정 결과 응답 변환
      return PatchPromotionResponse.from(after);
    } catch (Exception failure) {
      // 12) 결제 승인 이후 내부 후속 처리 실패 보상 요청
      compensateApplicationService.confirmPaymentFailure(
          CompensatePromotionPaymentCommand.from(
              before,
              request,
              providerResult.getProvider(),
              providerResult.getProviderPaymentKey(),
              providerResult.getProviderStatus(),
              providerResult.getAmount(),
              failure));

      // 13) 원본 실패 예외 전파
      throw failure;
    }
  }

  private ConfirmApplyProviderCommand confirmApplyProviderCommand(
      Promotion before, ConfirmPromotionPaymentRequest request) {
    return ConfirmApplyProviderCommand.builder()
        .orderId(before.getId())
        .productId(before.getTargetId())
        .provider("TOSS")
        .paymentKey(request.getPaymentKey())
        .idempotencyKey(request.getIdempotencyKey())
        .productPrice(before.getPromotionFee())
        .productQty(1L)
        .totalPrice(before.getPromotionFee())
        .currency(request.getCurrency())
        .build();
  }

  private CreateTargetPaymentCommand createTargetPaymentCommand(
      Promotion before, ConfirmPromotionPaymentRequest request, ConfirmProviderResult providerResult) {
    return CreateTargetPaymentCommand.builder()
        .targetType(PAYMENT_TARGET_TYPE_PROMOTION)
        .targetId(before.getId())
        .productId(before.getTargetId())
        .idempotencyKey(request.getIdempotencyKey())
        .productQty(1L)
        .provider(providerResult.getProvider())
        .amount(BigDecimal.valueOf(providerResult.getAmount()))
        .currency(providerResult.getCurrency())
        .providerPaymentKey(providerResult.getProviderPaymentKey())
        .providerStatus(providerResult.getProviderStatus())
        .paymentMethod(providerResult.getMethod())
        .approvedAt(providerResult.getApprovedAt())
        .rawReceipt(providerResult.getRawReceipt())
        .build();
  }
}
