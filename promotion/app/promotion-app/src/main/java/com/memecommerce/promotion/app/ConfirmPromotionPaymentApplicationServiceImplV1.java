package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.usecase.request.ConfirmTargetPaymentRequest;
import com.memecommerce.payment.port.usecase.response.ConfirmTargetPaymentResponse;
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
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmPromotionPaymentApplicationServiceImplV1 implements
    ConfirmPromotionPaymentApplicationServiceV1 {
  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_TOSS = "TOSS";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;
  private final PromotionCompensateApplicationServiceV1 compensateApplicationService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PromotionTargetResolver targetResolver;
  private final PaymentApplicationServiceV1 paymentApplicationService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final PromotionSchedulerServiceV1 schedulerService;

  @Override
  public PatchPromotionResponse confirmPayment(ConfirmPromotionPaymentRequest request) {
    // 1) Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 2) Promotion 결제 가능 여부 검증
    policies.validateConfirmPayment(before, request);

    // 3) PG 승인 및 Payment 저장
    ConfirmTargetPaymentResponse paymentResponse =
        paymentApplicationService.confirmTarget(confirmTargetPaymentRequest(before, request));

    try {
      // 4) Promotion 결제 완료 상태로 변경
      Promotion after = commandService.patch(PatchPromotionCommand.paymentCompleted(before));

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
    } catch (Exception failure) {
      // 7) 결제 완료 이후 Promotion 후속 처리 실패 보상
      compensateApplicationService.confirmPaymentFailure(
          CompensatePromotionPaymentCommand.from(
              before,
              request,
              paymentResponse.getProvider(),
              paymentResponse.getProviderPaymentKey(),
              paymentResponse.getProviderStatus(),
              paymentResponse.getAmount().longValue(),
              failure));
      throw failure;
    }
  }

  private ConfirmTargetPaymentRequest confirmTargetPaymentRequest(
      Promotion before, ConfirmPromotionPaymentRequest request) {
    return ConfirmTargetPaymentRequest.builder()
        .targetType(PAYMENT_TARGET_TYPE_PROMOTION)
        .targetId(before.getId())
        .itemTargetId(before.getTargetId())
        .providerCode(PROVIDER_TOSS)
        .paymentKey(request.getPaymentKey())
        .amount(before.getPromotionFee())
        .quantity(1L)
        .idempotencyKey(request.getIdempotencyKey())
        .currency(request.getCurrency())
        .build();
  }
}
