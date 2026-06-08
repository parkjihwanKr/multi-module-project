package com.memecommerce.promotion.app.policy.patch;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;

public interface PatchPromotionPolicy {
  void validate(Promotion before, PatchPromotionRequest request, PromotionTargetSnapshot targetSnapshot);
}
