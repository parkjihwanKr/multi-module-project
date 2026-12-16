package com.memecommerce.order.infra.delivery.service;

import com.memecommerce.order.infra.delivery.repository.AutoConfirmCompletedOrderDdbAdapterV1;
import com.memecommerce.order.port.delivery.service.AutoConfirmCompletedOrderServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.AutoConfirmCompletedOrderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AutoConfirmCompletedOrderServiceImplV1 implements AutoConfirmCompletedOrderServiceV1 {
  private final Clock clock;
  private final AutoConfirmCompletedOrderDdbAdapterV1 adapter;

  @Override
  public void confirmDueProducts() {
    adapter.confirmDueProducts(Instant.now(clock));
  }

  @Override
  public AutoConfirmCompletedOrderResult confirm(AutoConfirmCompletedOrderCommand command) {
    return adapter.confirm(command, Instant.now(clock));
  }
}
