package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import com.memecommerce.promotion.port.usecase.command.RegisterPromotionCommand;

public interface PromotionCommandServiceV1 {
  Promotion register(RegisterPromotionCommand command);
  Promotion patch(PatchPromotionCommand command);
}
