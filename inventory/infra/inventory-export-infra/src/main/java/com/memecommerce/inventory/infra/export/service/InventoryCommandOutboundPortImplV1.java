package com.memecommerce.inventory.infra.export.service;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.infra.export.repository.InventoryCommandOutboundAdapterV1;
import com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReleaseInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
public class InventoryCommandOutboundPortImplV1 implements InventoryCommandOutboundPortV1 {
  private final Clock clock;
  private final InventoryCommandOutboundAdapterV1 repository;
  @Override
  public void deleteFailedFileDraft(String productId, String sourceOutboxId) {
    repository.deleteFailedFileDraft(productId, sourceOutboxId);
  }

  @Override
  public InventorySnapshot create(CreateInventoryCommand command) {
    Inventory inventory = repository.create(command, getNow());
    return InventorySnapshot.of(inventory.getProductId(), inventory.getAvailableQty(),
        inventory.getReservedQty(), inventory.getTotalQty(), inventory.getVer());
  }

  @Override
  public InventorySnapshot reserve(ReserveInventoryCommand command){
    Inventory inventory = repository.reserve(command, getNow());
    return InventorySnapshot.of(
        inventory.getProductId(), inventory.getAvailableQty(),
        inventory.getReservedQty(), inventory.getTotalQty(), inventory.getVer());
  }

  @Override
  public InventorySnapshot release(ReleaseInventoryCommand command){
    Inventory inventory = repository.release(command, getNow());
    return InventorySnapshot.of(
        inventory.getProductId(), inventory.getAvailableQty(),
        inventory.getReservedQty(), inventory.getTotalQty(), inventory.getVer());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
