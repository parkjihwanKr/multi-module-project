package com.memecommerce.promotion.app.policy.apply;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;

public interface ApplyPromotionPolicy {
  void validate(PromotionStatus status, PromotionCancelReason reason);
}
