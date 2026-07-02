package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;

public interface OrderCommandServiceV1 {
  Order prepare(DraftPrepareCommand cmd);
  Order cancel(CancelTxnCommand cmd);
  PatchTxnResult patch(PatchTxnCommand cmd);
  Order markPaidIfAwaitingPayment(String orderId);
  Order markStatusIfAwaitingPayment(String orderId, String nextStatus);
  Order refund(RefundSyncOrderCommand cmd);
  void softDeleteOrRestore(DeleteRestoreCommand command);
}
