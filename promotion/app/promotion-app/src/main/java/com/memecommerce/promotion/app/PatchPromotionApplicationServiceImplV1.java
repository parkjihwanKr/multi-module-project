package com.memecommerce.promotion.app;

import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchPromotionApplicationServiceImplV1 implements PatchPromotionApplicationServiceV1 {
  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;
  private final PromotionTargetResolver targetResolver;

  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    Promotion before = queryService.getById(request.getId());
    PromotionTargetSnapshot target =
        targetResolver.get(before.getTargetType(), before.getTargetId());
    policies.validatePatch(before, request, target);
    return PatchPromotionResponse.from(commandService.patch(PatchPromotionCommand.from(request)));
  }
}
