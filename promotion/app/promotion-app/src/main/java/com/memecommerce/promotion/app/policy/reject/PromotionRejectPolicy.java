package com.memecommerce.promotion.app.policy.reject;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;

public interface PromotionRejectPolicy {
  void validate(PromotionStatus status, PromotionCancelReason reason);
}
