package com.memecommerce.promotion.port.export.service;

import com.memecommerce.promotion.port.export.usecase.command.PutPaymentConfirmedPromotionOutboxCommand;

public interface PromotionOutboxOutboundPortV1 {
  void confirmPayment(PutPaymentConfirmedPromotionOutboxCommand command);
}
