package com.memecommerce.promotion.port.register.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand;

public interface RegisterPromotionServiceV1 {
  Promotion register(RegisterPromotionCommand command);
}
