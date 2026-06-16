package com.memecommerce.promotion.infra.export;

import com.memecommerce.promotion.port.export.PromotionQueryOutboundPortV1;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionQueryOutboundPortImplV1 implements PromotionQueryOutboundPortV1 {

  private final PromotionQueryRepositoryV1 promotionQueryRepository;

  @Override
  public Integer getMyPromotionTotalCount(String sub) {
    return promotionQueryRepository.getSummaryBySub(sub)
        .map(summary -> summary.getTotalCount())
        .orElse(0);
  }
}
