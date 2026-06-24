package com.memecommerce.promotion.app;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.RegisterPromotionResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RegisterPromotionApplicationServiceImplV1
    implements RegisterPromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;
  private final PromotionTargetResolver targetResolver;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  @Override
  public RegisterPromotionResponse register(RegisterPromotionRequest request) {
    // 1) 등록할 수 있는 권한이 있는 유저 조회
    userQueryOutboundPort.validateSellerOrAdminOrThrow(request.getSub());

    // 2) 프로모션 대상 스냅샷 조회
    PromotionTargetSnapshot target =
        targetResolver.get(request.getTargetType(), request.getTargetId());

    // 3) 프로모션 등록 정책 검증
    policies.validateRegister(
        request.getSub(),
        request.getTargetId(),
        target.getId(),
        target.getOwnerSub(),
        target.getSaleStartAt(),
        target.getSaleEndAt(),
        request.getStartAt(),
        request.getEndAt());

    // 4) 등록 기간과 수용량 검증
    int registeredCount =
        queryService.countOverlappingRegistrationPeriod(
            request.getType(), request.getStartAt(), request.getEndAt());
    policies.validateRegistrationPeriod(
        request.getType(), request.getStartAt(), request.getEndAt(), registeredCount);
    policies.validateRegistrationPeriodCapacity(request.getType(), registeredCount);

    // 5) 프로모션 등록 요청
    Promotion promotion = commandService.register(RegisterPromotionCommand.from(request));

    // 6) 프로모션 등록 최종 응답
    return RegisterPromotionResponse.from(promotion);
  }
}
