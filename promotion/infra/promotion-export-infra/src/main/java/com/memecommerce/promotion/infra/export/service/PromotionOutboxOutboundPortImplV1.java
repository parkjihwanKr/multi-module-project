package com.memecommerce.promotion.infra.export.service;

import com.memecommerce.promotion.infra.export.repository.PromotionOutboxOutboundDdbAdapterV1;
import com.memecommerce.promotion.port.export.service.PromotionOutboxOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PutPaymentConfirmedPromotionOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionOutboxOutboundPortImplV1 implements PromotionOutboxOutboundPortV1 {
  private final Clock clock;
  private final PromotionOutboxOutboundDdbAdapterV1 adapter;

  @Override
  public void confirmPayment(PutPaymentConfirmedPromotionOutboxCommand command) {
    adapter.confirmPayment(command, Instant.now(clock));
  }
}
