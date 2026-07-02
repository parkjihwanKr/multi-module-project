package com.memecommerce.order.infra.event.export.service;

import com.memecommerce.order.export.event.service.OrderEventOutboundPortV1;
import com.memecommerce.order.export.event.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.infra.event.export.repository.OrderEventOutboundDdbAdapterV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderEventOutboundPortImplV1 implements OrderEventOutboundPortV1 {
  private final Clock clock;
  private final OrderEventOutboundDdbAdapterV1 adapter;

  @Override
  public void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command) {
    adapter.putOutboxRequested(command, Instant.now(clock));
  }
}
