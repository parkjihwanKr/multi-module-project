package com.memecommerce.promotion.infra.export.service;

import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.infra.export.repository.PromotionOutboundDdbAdapterV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.snapshot.PromotionPaymentSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionQueryOutboundPortImplV1 implements PromotionQueryOutboundPortV1 {

  private final PromotionOutboundDdbAdapterV1 adapter;

  @Override
  public Integer getMyPromotionTotalCount(String sub) {
    return adapter.getSummaryBySub(sub)
        .map(PromotionSummary::getTotalCount)
        .orElse(0);
  }

  @Override
  public Optional<PromotionPaymentSnapshot> getPaymentSnapshot(String promotionId) {
    return adapter.getById(promotionId).map(PromotionPaymentSnapshot::from);
  }
}
