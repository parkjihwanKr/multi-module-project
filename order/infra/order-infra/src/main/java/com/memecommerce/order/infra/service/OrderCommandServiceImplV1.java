package com.memecommerce.order.infra.service;

import com.memecommerce.order.infra.repository.OrderCommandDdbAdapterV1;
import com.memecommerce.order.infra.repository.OrderTxnDdbAdapterV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCommandServiceImplV1 implements OrderCommandServiceV1 {
  private final Clock clock;
  private final OrderCommandDdbAdapterV1 commandAdapter;
  private final OrderTxnDdbAdapterV1 txnAdapter;

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd) {
    return txnAdapter.patch(cmd, getNow());
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command) {
    commandAdapter.softDeleteOrRestore(command, getNow());
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
