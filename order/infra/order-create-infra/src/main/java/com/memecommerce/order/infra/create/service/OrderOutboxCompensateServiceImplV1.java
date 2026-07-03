package com.memecommerce.order.infra.create.service;

import com.memecommerce.order.infra.create.repository.CreateOrderOutboxCompensateDdbAdapterV1;
import com.memecommerce.order.port.create.compensate.command.CreateOrderOutboxPrepareCompensateCommand;
import com.memecommerce.order.port.create.compensate.service.CreateOrderOutboxCompensateServiceV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboxCompensateServiceImplV1 implements CreateOrderOutboxCompensateServiceV1 {
  private final Clock clock;
  private final CreateOrderOutboxCompensateDdbAdapterV1 adapter;

  @Override
  public void request(CreateOrderOutboxPrepareCompensateCommand req) {
    adapter.request(req, Instant.now(clock));
  }

}
