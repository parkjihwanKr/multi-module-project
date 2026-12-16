package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;

public interface OrderCommandServiceV1 {
  PatchTxnResult patch(PatchTxnCommand cmd);

  void softDeleteOrRestore(DeleteRestoreCommand command);
}
