package com.memecommerce.promotion.port.refund.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.refund.usecase.command.PatchPromotionCommand;

public interface RefundPromotionServiceV1 {
  Promotion refund(PatchPromotionCommand command);
}
