package com.memecommerce.order.port.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Instant;

public interface OrderTxnRepositoryV2 {
  void prepareNew(DraftPrepareCommand cmd, Instant now);
  void prepareReuse(DraftPrepareCommand cmd, Instant now);
  void prepareOverwrite(DraftPrepareCommand cmd, Instant now);
  Order cancel(CancelTxnCommand command, Instant now);
  PatchTxnResult patch(PatchTxnCommand command, Instant now);
  void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now);
  boolean tryMarkOutboxProcessing(String outboxId, Instant now);
  void markOutboxPublished(String outboxId, Instant now);
  void markOutboxProcessing(String outboxId, Instant now);
  void markOutboxDone(String outboxId, Instant now);
  void markOutboxDone(String orderId, String refundIdemKey, String outboxId, Instant now);
  void markOutboxFailed(String outboxId, String lastError, Instant now);
  Order refundSync(RefundSyncOrderCommand cmd, Instant now);
  void putOutboxRequested(PatchTxnCommand command, Instant now);
}
