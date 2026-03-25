package com.memecommerce.order.port.repository;

import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;

public interface OrderOutboxRepositoryV1 {
  void putPrepareOutboxRequested(PrepareOutboxCommand c);
  void markOutboxPublished(String outboxId);
  void markOutboxDone(String outboxId);
}
