package com.memecommerce.promotion.app.policy.patch;

import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;

public interface PatchPromotionPolicy {
  void validate(Promotion before, PatchPromotionRequest request, PromotionTargetSnapshot targetSnapshot);
}
