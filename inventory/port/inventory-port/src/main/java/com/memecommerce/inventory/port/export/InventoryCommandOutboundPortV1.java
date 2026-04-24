package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;

public interface InventoryCommandOutboundPortV1 {
  InventorySnapshot restock(RestockInventoryCommand command);
  InventorySnapshot reserved(ReserveInventoryCommand command);
  InventorySnapshot consume(String productId, Long qty);
  InventorySnapshot release(String productId, Long qty);
}
