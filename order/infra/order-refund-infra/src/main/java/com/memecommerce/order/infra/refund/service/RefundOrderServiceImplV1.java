package com.memecommerce.order.infra.refund.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.refund.repository.RefundOrderRepositoryV1;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundOrderServiceImplV1 implements RefundOrderServiceV1 {
  private final Clock clock;
  private final RefundOrderRepositoryV1 repository;

  @Override
  public Order refund(RefundSyncOrderCommand command) {
    return repository.refund(command, Instant.now(clock));
  }
}
