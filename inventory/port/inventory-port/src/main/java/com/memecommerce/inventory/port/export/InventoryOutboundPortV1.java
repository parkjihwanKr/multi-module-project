package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.inventory.port.usecase.command.InventoryDecreaseCommand;

@Deprecated
public interface InventoryOutboundPortV1 {
  InventorySnapshot create(String productId, Long quantity);
  InventorySnapshot findByProductId(String productId);
  InventorySnapshot decrease(InventoryDecreaseCommand command, String mode);
  InventorySnapshot restore(InventoryDecreaseCommand command);
}
