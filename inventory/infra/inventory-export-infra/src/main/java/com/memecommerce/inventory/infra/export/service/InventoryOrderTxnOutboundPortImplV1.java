package com.memecommerce.inventory.infra.export.service;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import com.memecommerce.inventory.infra.export.repository.InventoryOrderTxnDdbAdapterV1;
import com.memecommerce.inventory.port.export.service.InventoryOrderTxnOutboundPortV1;
import com.memecommerce.inventory.port.export.usecase.command.InventoryOrderTxnCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class InventoryOrderTxnOutboundPortImplV1 implements InventoryOrderTxnOutboundPortV1 {
  private final InventoryOrderTxnDdbAdapterV1 adapter;
  public List<AtomicWrite> plan(InventoryOrderTxnCommand command) { return List.of(adapter.plan(command)); }
}
