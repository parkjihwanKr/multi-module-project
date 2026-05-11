package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.command.CompensatePromotionPaymentCommand;

public interface PromotionCompensateApplicationServiceV1 {
  void confirmPaymentFailure(CompensatePromotionPaymentCommand command);
}
