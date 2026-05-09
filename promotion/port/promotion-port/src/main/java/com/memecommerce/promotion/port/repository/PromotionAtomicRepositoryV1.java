package com.memecommerce.promotion.port.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;
import java.time.Instant;

public interface PromotionAtomicRepositoryV1 {
  void create(Promotion promotion);
  Promotion patch(PatchPromotionCommand command, Instant now);
  void restore(SoftDeleteOrRestorePromotionCommand command, Instant now);
  void softDelete(SoftDeleteOrRestorePromotionCommand command, Instant now);
}
