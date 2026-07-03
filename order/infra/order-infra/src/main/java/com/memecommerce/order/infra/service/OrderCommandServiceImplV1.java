package com.memecommerce.order.infra.service;

import com.memecommerce.order.infra.repository.OrderAtomicRepositoryImplV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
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
  private final OrderAtomicRepositoryImplV1 orderAtomicRepository;
  private final OrderTxnRepositoryV2 orderTxnRepository;

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd) {
    return orderTxnRepository.patch(cmd, getNow());
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command) {
    orderAtomicRepository.softDeleteOrRestore(command, getNow());
  }
  
  private Instant getNow(){
    return Instant.now(clock);
  }
}
