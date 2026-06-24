package com.memecommerce.promotion.app;

import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundPromotionProviderCommand;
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
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundPromotionApplicationServiceImplV1
    implements RefundPromotionApplicationServiceV1 {

  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String ROLE_ADMIN = "ADMIN";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  @Override
  public RefundPromotionResponse refund(RefundPromotionRequest request) {
    // 1) 판매자 또는 관리자 권한 검증
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    // 2) 환불 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) 소유자 또는 관리자 검증
    validateRefundRequester(request.getSub(), before);

    // 4) 환불 가능 상태 검증
    validateRefundable(before);

    // 5) 결제 환불 처리
    PaymentSnapshot refundingPayment =
        refundPromotionPayment(
            before,
            request.getCancelReason().getCode(),
            refundIdempotencyKey(request.getIdempotencyKey()));

    // 6) Promotion 환불 완료 상태 반영
    Promotion after = commandService.patch(PatchPromotionCommand.refund(request, before));

    // 7) 환불 결과 응답 변환
    return RefundPromotionResponse.of(
        after,
        refundIdempotencyKey(request.getIdempotencyKey()),
        refundingPayment.getAmount());
  }

  private PaymentSnapshot refundPromotionPayment(
      Promotion promotion,
      String cancelReason,
      String refundIdempotencyKey) {
    PaymentSnapshot refundingPayment =
        paymentCommandOutboundPort.refundTarget(
            RefundTargetPaymentCommand.of(
                PAYMENT_TARGET_TYPE_PROMOTION,
                promotion.getId(),
                cancelReason,
                refundIdempotencyKey));

    if (refundingPayment.getPaymentKey() == null || refundingPayment.getAmount() == null) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "환불에 필요한 결제 정보가 없습니다.");
    }

    paymentProviderGatewayService.refundPromotion(
        RefundPromotionProviderCommand.of(
            promotion.getId(),
            refundingPayment.getPaymentKey(),
            cancelReason,
            refundingPayment.getProvider(),
            BigDecimal.valueOf(refundingPayment.getAmount()),
            null,
            refundIdempotencyKey));

    return refundingPayment;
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
          "결제가 완료된 활성 프로모션만 환불할 수 있습니다.");
    }
  }

  private static String refundIdempotencyKey(String clientIdempotencyKey) {
    return "REFUND_PROMOTION:" + clientIdempotencyKey;
  }

}
