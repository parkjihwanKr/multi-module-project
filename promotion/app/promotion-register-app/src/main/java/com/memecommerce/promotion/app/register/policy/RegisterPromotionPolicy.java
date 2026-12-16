package com.memecommerce.promotion.app.register.policy;

import com.memecommerce.promotion.domain.entity.PromotionType;
import java.time.Instant;
import java.time.ZoneId;

public interface RegisterPromotionPolicy {
  void validate(
      String requesterSub, String promotionProductId,
      Instant startAt, Instant endAt, ZoneId timeZone,
      PromotionType type, int registeredCount);
}
