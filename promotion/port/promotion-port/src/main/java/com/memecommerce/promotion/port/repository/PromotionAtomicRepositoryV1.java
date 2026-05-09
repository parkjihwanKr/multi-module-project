package com.memecommerce.promotion.port.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.time.Instant;

public interface PromotionAtomicRepositoryV1 {
  void create(Promotion promotion);
  Promotion patch(PatchPromotionCommand command, Instant now);
}
