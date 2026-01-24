package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.txn.command.OrderDraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import java.util.Map;

public interface OrderOutboxProcessorApplicationServiceV1 {
  void requestPrepareCompensate(
      OrderDraftPrepareCommand orderDraftPrepareCommand,
      Long reservedQty,
      PrepareMode prepareMode,
      String productId,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied,
      boolean invRollbackFailed,
      boolean holdRollbackFailed);

  void consumePayload(Map<String, Object> payload);
}
