package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.outbox.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;

// CommandService : 반환은 무조건 Order
//  그러나, OrderOutbox의 정보를 반환해야할 경우에만, Projection 허용 -> 거의 없음
public interface OrderCommandServiceV1 {
  Order prepare(DraftPrepareCommand cmd);
  Order cancel(CancelTxnCommand cmd);
  PatchTxnResult patch(PatchTxnCommand cmd);
  Order markPaidIfAwaitingPayment(String orderId);
  void refund(RefundSyncOrderCommand cmd);
  void softDeleteOrRestore(DeleteRestoreCommand command);
  void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command);
}
