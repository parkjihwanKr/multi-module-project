package com.memecommerce.promotion.app;

import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchPromotionApplicationServiceImplV1 implements PatchPromotionApplicationServiceV1 {

  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;
  private final PromotionPolicies policies;

  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  @Override
  public PatchPromotionResponse patch(PatchPromotionRequest request) {
    // 1) 수정 대상 Promotion 조회
    Promotion before = queryService.getById(request.getId());

    // 2) 수정 검증에 필요한 상품 스냅샷 조회
    ProductSalesSnapshot productSalesSnapshot =
        productQueryOutboundPort.getOnSalesSnapshot(before.getProductId());

    // 3) Promotion 수정 정책 검증 - 등록 또는 거절 상태
    policies.validatePatch(before, request, productSalesSnapshot);

    // 4) Promotion 수정 처리
    Promotion after = commandService.patch(PatchPromotionCommand.from(request));

    // 5) 수정 결과 응답 변환
    return PatchPromotionResponse.from(after);
  }
}
