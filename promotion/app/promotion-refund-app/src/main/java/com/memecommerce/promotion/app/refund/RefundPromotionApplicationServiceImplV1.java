package com.memecommerce.promotion.app.refund;

import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.usecase.command.PutRefundRequestedOrderOutboxCommand;
import com.memecommerce.promotion.contract.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.RefundPromotionResponse;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.refund.service.RefundPromotionServiceV1;
import com.memecommerce.promotion.port.refund.usecase.command.PatchPromotionCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundPromotionApplicationServiceImplV1
    implements RefundPromotionApplicationServiceV1 {

  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String ROLE_ADMIN = "ADMIN";

  private final PromotionQueryServiceV1 queryService;
  private final RefundPromotionServiceV1 commandService;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final OrderOutboundPortV1 orderOutboundPort;
  private final NotificationOutboundPortV1 notificationOutboundPort;
  private final String adminNotificationTargetKey;

  @Override
  public RefundPromotionResponse refund(RefundPromotionRequest request) {
    // 1) 판매자 또는 관리자 권한 검증
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    // 2) 환불 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) 소유자 또는 관리자 검증
    validateRefundRequester(request.getSub(), before);

    // 4) 환불 가능한 상태 검증
    validateRefundable(before);

    // 5) Order 환불 요청 등록 및 outbox 생성
    OrderSnapshot refundingOrder = requestOrderRefund(before, request);

    // 6) Promotion 환불 요청 상태 반영
    Promotion after = recordPromotionRefund(before, request);

    // 7) 관리자 알림 Outbox 생성
    requestRefundNotification(after, request);

    // 8) 환불 요청 결과 응답 변환
    return RefundPromotionResponse.of(
        after.getId(),
        after.getTargetType().getCode(),
        after.getTargetId(),
        after.getUserSub(),
        after.getStatus().getCode(),
        after.getPreviousStatus().getCode(),
        after.getCancelReason().getCode(),
        refundingOrder.getIdempotencyKey(),
        refundingOrder.getPrice() == null ? null : refundingOrder.getPrice().longValue());
  }

  private OrderSnapshot requestOrderRefund(Promotion before, RefundPromotionRequest request) {
    try {
      return orderOutboundPort.putRefundRequestedOutbox(
          PutRefundRequestedOrderOutboxCommand.of(
              PAYMENT_TARGET_TYPE_PROMOTION,
              before.getId(),
              before.getUserSub(),
              request.getIdempotencyKey(),
              request.getCancelReason()));
    } catch (RuntimeException failure) {
      markRefundCompensationRequired(before, failure);
      throw refundCompensationRequired(failure);
    }
  }

  private Promotion recordPromotionRefund(Promotion before, RefundPromotionRequest request) {
    try {
      return commandService.refund(PatchPromotionCommand.refund(
          request.getCancelReason(), before));
    } catch (RuntimeException failure) {
      markRefundCompensationRequired(before, failure);
      throw refundCompensationRequired(failure);
    }
  }

  private void requestRefundNotification(Promotion promotion, RefundPromotionRequest request) {
    notificationOutboundPort.createOutbox(
        CreateNotificationOutboxCommand.promotionRefundRequestedForAdmin(
            adminNotificationTargetKey,
            request.getSub(),
            promotion.getId(),
            promotion.getTargetType().getCode(),
            promotion.getTargetId(),
            request.getCancelReason()));
  }

  private void markRefundCompensationRequired(Promotion before, RuntimeException failure) {
    try {
      commandService.refund(PatchPromotionCommand.refundCompensationRequired(before));
    } catch (RuntimeException compensationFailure) {
      failure.addSuppressed(compensationFailure);
    }
  }

  private PromotionCustomException refundCompensationRequired(RuntimeException failure) {
    String message = failure.getMessage();
    if (message == null || message.isBlank()) {
      message = "프로모션 환불 처리 실패로 보상 처리가 필요합니다.";
    }
    return new PromotionCustomException(
        PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
        "프로모션 환불 처리 실패로 보상 처리가 필요합니다. cause=" + message);
  }

  private void validateRefundRequester(String sub, Promotion promotion) {
    if (promotion.getUserSub().equals(sub)) {
      return;
    }

    UserIdentitySnapshot requester = userQueryOutboundPort.getIdentitySnapshot(sub);
    if (!ROLE_ADMIN.equals(requester.getRole())) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "본인의 프로모션만 환불할 수 있습니다.");
    }
  }

  private void validateRefundable(Promotion promotion) {
    if (promotion.getStatus() != PromotionStatus.IN_PROGRESS) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "결제가 완료된 진행 중 프로모션만 환불할 수 있습니다.");
    }
  }
}
