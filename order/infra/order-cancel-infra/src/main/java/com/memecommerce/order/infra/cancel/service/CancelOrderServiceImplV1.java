package com.memecommerce.order.infra.cancel.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.cancel.repository.CancelOrderRepositoryV1;
import com.memecommerce.order.port.cancel.service.CancelOrderServiceV1;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CancelOrderServiceImplV1 implements CancelOrderServiceV1 {

  private final Clock clock;
  private final CancelOrderRepositoryV1 repository;
  @Override
  public Order cancel(CancelTxnCommand command) {
    return repository.cancel(command, Instant.now(clock));
  }
}
