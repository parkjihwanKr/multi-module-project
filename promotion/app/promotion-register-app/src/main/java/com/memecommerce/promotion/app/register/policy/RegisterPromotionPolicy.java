package com.memecommerce.promotion.app.register.policy;

import com.memecommerce.promotion.domain.entity.PromotionType;
import java.time.Instant;

public interface RegisterPromotionPolicy {
  void validate(
      String requesterSub, String promotionProductId,
      Instant startAt, Instant endAt,
      PromotionType type, int registeredCount);
}
