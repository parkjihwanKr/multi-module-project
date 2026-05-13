package com.memecommerce.promotion.app.policy.softdelete;

import java.time.Instant;

public interface SoftDeleteOrRestorePromotionPolicy {
  void validate(Instant deletedAt, boolean isFlags);
}
