package com.memecommerce.promotion.app;

import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.port.export.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.export.usecase.command.RequestRefundPaymentCommand;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.RefundPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.RefundPromotionResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundPromotionApplicationServiceImplV1
    implements RefundPromotionApplicationServiceV1 {

  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String ROLE_ADMIN = "ADMIN";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PaymentOutboundPortV1 paymentOutboundPort;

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

    // 5) Payment 환불 요청 등록 및 outbox 생성
    PaymentSnapshot refundingPayment =
        paymentOutboundPort.requestRefund(
            RequestRefundPaymentCommand.of(
                PAYMENT_TARGET_TYPE_PROMOTION,
                before.getId(),
                request.getCancelReason().getCode(),
                refundIdempotencyKey(request.getIdempotencyKey()),
                request.getSub()));

    // 6) Promotion 환불 요청 상태 반영
    Promotion after = commandService.patch(PatchPromotionCommand.refund(request, before));

    // 7) 환불 요청 결과 응답 변환
    return RefundPromotionResponse.of(
        after,
        refundIdempotencyKey(request.getIdempotencyKey()),
        refundingPayment.getAmount());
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

  private static String refundIdempotencyKey(String clientIdempotencyKey) {
    return "REFUND_PROMOTION:" + clientIdempotencyKey;
  }
}
