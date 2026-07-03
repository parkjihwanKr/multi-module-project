package com.memecommerce.order.port.repository;

import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Instant;

public interface OrderTxnRepositoryV2 {
  void prepareNew(DraftPrepareCommand cmd, Instant now);
  void prepareReuse(DraftPrepareCommand cmd, Instant now);
  void prepareOverwrite(DraftPrepareCommand cmd, Instant now);
  PatchTxnResult patch(PatchTxnCommand command, Instant now);
  void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now);
}
