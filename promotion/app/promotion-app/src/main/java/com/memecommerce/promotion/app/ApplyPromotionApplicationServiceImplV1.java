package com.memecommerce.promotion.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.ApplyPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.ConfirmPromotionPaymentApplicationServiceV1;
import com.memecommerce.promotion.port.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RejectPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApplyPromotionApplicationServiceImplV1 implements ApplyPromotionApplicationServiceV1 {

  private static final String PAYMENT_TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String PROVIDER_STATUS_DONE = "DONE";
  private static final String ROLE_ADMIN = "ADMIN";

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public PatchPromotionResponse apply(ApplyPromotionRequest request) {
    // 1) 관리자 권한 검증
    userQueryOutboundPort.validAdminRole(request.getSub());

    // 2) 승인 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) Promotion 승인 정책 검증
    policies.validateApply(before.getStatus(), null);

    // 4) Promotion 승인 상태 변경
    Promotion after = commandService.patch(PatchPromotionCommand.apply(request, before));

    // 5) 승인 결과 응답 변환
    return PatchPromotionResponse.from(after);
  }
}
