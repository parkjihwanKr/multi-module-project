package com.memecommerce.promotion.app.policy;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;

public interface PromotionApplyPolicy {
  void validate(PromotionStatus status, PromotionCancelReason reason);
}
