package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;

public interface OrderCommandServiceV1 {
  Order prepareDraft(DraftPrepareCommand cmd);
  Order cancelSync(CancelTxnCommand cmd);
}