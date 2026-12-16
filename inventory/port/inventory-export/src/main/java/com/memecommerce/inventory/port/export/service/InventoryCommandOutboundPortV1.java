package com.memecommerce.inventory.port.export.service;

import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.inventory.port.export.usecase.command.ReleaseInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;

public interface InventoryCommandOutboundPortV1 {
  void deleteFailedFileDraft(String productId, String sourceOutboxId);
  InventorySnapshot create(com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand command);
  InventorySnapshot reserve(ReserveInventoryCommand command);
  InventorySnapshot release(ReleaseInventoryCommand command);
}
