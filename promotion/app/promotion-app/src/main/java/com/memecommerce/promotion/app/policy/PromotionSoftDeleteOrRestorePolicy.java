package com.memecommerce.promotion.app.policy;

import java.time.Instant;

public interface PromotionSoftDeleteOrRestorePolicy {
  void validate(Instant deletedAt, boolean isFlags);
}
