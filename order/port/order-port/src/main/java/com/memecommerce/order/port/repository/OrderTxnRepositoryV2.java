package com.memecommerce.order.port.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;

public interface OrderTxnRepositoryV2 {
  void prepareNew(DraftPrepareCommand cmd);
  void prepareReuse(DraftPrepareCommand cmd);
  void prepareOverwrite(DraftPrepareCommand cmd);
  Order cancel(CancelTxnCommand command);
  void putPrepareOutboxRequested(PrepareOutboxCommand c);
  void markOutboxProcessing(String outboxId);
  void markOutboxDone(String outboxId);
  void markOutboxFailed(String outboxId, String lastError);
}
