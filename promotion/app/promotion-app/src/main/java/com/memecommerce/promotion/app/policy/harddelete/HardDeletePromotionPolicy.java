package com.memecommerce.promotion.app.policy.harddelete;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.time.Instant;
import java.util.List;

public interface HardDeletePromotionPolicy {
  List<Promotion> filterTargets(List<Promotion> promotions, Instant now);
}
