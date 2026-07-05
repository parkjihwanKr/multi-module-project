package com.memecommerce.promotion.app;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.contract.app.RejectPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.contract.usecase.support.PromotionResponseSupport;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RejectPromotionApplicationServiceImplV1 implements
    RejectPromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public PatchPromotionResponse reject(RejectPromotionRequest request) {
    // 1) 관리자 권한 검증
    userQueryOutboundPort.validAdminRole(request.getSub());

    // 2) 거절 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) Promotion 거절 정책 검증
    policies.validateReject(before.getStatus(), PromotionCancelReason.from(request.getCancelReason()));

    // 4) Promotion 거절 상태 변경
    Promotion after = commandService.patch(PatchPromotionCommand.reject(
        request.getId(), request.getCancelReason(), before.getUserSub(), before.getPreviousStatus()));

    // 5) 거절 결과 응답 변환
    return toResponse(after);
  }

  private PatchPromotionResponse toResponse(Promotion promotion) {
    return PatchPromotionResponse.of(
        promotion.getId(),
        promotion.getTargetType().getCode(),
        promotion.getTargetId(),
        promotion.getUserSub(),
        promotion.getType().getCode(),
        promotion.getStatus().getCode(),
        promotion.getPreviousStatus().getCode(),
        promotion.getCancelReason().getCode(),
        promotion.getTitle(),
        promotion.getDescription(),
        PromotionResponseSupport.decimal(promotion.getPromotionFee()),
        PromotionResponseSupport.isoInstant(promotion.getStartAt()),
        PromotionResponseSupport.isoInstant(promotion.getEndAt()),
        PromotionResponseSupport.isoInstant(promotion.getCreatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()),
        PromotionResponseSupport.isoInstant(promotion.getDeletedAt()));
  }

  private String productIdOf(Promotion promotion) {
    return PromotionTargetType.PRODUCT.equals(promotion.getTargetType())
        ? promotion.getTargetId()
        : null;
  }
}
