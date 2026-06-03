package com.memecommerce.promotion.app.policy.softdelete;

import com.memecommerce.promotion.domain.entity.Promotion;

public interface SoftDeleteOrRestorePromotionPolicy {
  void validate(Promotion before, boolean isFlags);
}
