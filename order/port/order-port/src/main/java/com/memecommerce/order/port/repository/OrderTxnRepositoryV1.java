package com.memecommerce.order.port.repository;

import com.memecommerce.order.port.usecase.txn.command.OrderDraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.result.PrepareTxnResult;

public interface OrderTxnRepositoryV1 {
//   PrepareTxnResult prepare(PrepareTxnCommand command);
   PrepareTxnResult prepare(OrderDraftPrepareCommand command);
//   CreateTxnResult create(CreateTxnCommand command);
//   // CancelTxnResult cancel(CancelTxnCommand command);
//   CancelTxnResult cancelSync(CancelTxnCommand command);
//   void cancelAsync(CancelPrepareOutboxEvent event);
//   UpdateTxnResult update(UpdateTxnCommand command);

   // outbox: REQUESTED 생성(멱등)
   void putPrepareOutboxRequested(PrepareOutboxCommand command);

   // outbox: REQUESTED -> PUBLISHED (멱등/조건)
   void markOutboxPublished(String outboxId);

   // outbox: PUBLISHED -> DONE (멱등/조건)
   void markOutboxDone(String outboxId);
}

