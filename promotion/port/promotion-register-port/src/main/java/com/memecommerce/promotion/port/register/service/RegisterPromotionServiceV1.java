package com.memecommerce.promotion.port.register.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand;
import java.time.Instant;

public interface RegisterPromotionServiceV1 {
  int countOverlappingRegistrationPeriod(Instant startAt, Instant endAt);
  boolean existsByTargetIdAndType(String targetId, PromotionType type);
  Promotion register(RegisterPromotionCommand command);

}
