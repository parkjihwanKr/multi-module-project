package com.memecommerce.promotion.app.policy.registrationperiod;

import com.memecommerce.promotion.domain.entity.PromotionType;
import java.time.Instant;

public interface PromotionRegistrationPeriodPolicy {
  void validate(PromotionType type, Instant startAt, Instant endAt, int registeredCount);
  void validateCapacity(PromotionType type, int registeredCount);
  int registrationLimit(PromotionType type);
}
