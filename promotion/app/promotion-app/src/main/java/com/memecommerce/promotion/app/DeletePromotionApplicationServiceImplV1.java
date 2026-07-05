package com.memecommerce.promotion.app;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.contract.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.SoftDeleteOrRestorePromotionRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeletePromotionApplicationServiceImplV1 implements
    DeletePromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePromotionRequest request) {
    // 1) 판매자 권한 검증
    userQueryOutboundPort.validateSellerOrThrow(request.getSub());

    // 2) 삭제/복원 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 3) Promotion 삭제/복원 정책 검증
    policies.validateSoftDeleteOrRestore(before, request.isFlags());

    // 4) 삭제/복원 Command 생성
    SoftDeleteOrRestorePromotionCommand command =
        SoftDeleteOrRestorePromotionCommand.of(
            request.getSub(),
            request.getId(),
            request.isFlags());

    // 5) 요청 플래그에 따라 복원 또는 소프트 삭제 처리
    if (request.isFlags()) {
      commandService.restore(command);
    } else {
      commandService.softDelete(command);
    }
  }
}