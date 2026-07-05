package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.SoftDeleteOrRestorePromotionCommand;

public interface PromotionCommandServiceV1 {
  Promotion patch(PatchPromotionCommand command);
  void softDelete(SoftDeleteOrRestorePromotionCommand command);
  void restore(SoftDeleteOrRestorePromotionCommand command);
}
