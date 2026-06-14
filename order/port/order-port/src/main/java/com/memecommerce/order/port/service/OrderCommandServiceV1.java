package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.outbox.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;

// CommandService : 諛섑솚? 臾댁“嫄?Order
//  洹몃윭?? OrderOutbox???뺣낫瑜?諛섑솚?댁빞??寃쎌슦?먮쭔, Projection ?덉슜 -> 嫄곗쓽 ?놁쓬
public interface OrderCommandServiceV1 {
  Order prepare(DraftPrepareCommand cmd);
  Order cancel(CancelTxnCommand cmd);
  PatchTxnResult patch(PatchTxnCommand cmd);
  Order markPaidIfAwaitingPayment(String orderId);
  void refund(RefundSyncOrderCommand cmd);
  void softDeleteOrRestore(DeleteRestoreCommand command);
  void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command);
}
