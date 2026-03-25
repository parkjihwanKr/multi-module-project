package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.snapshot.InventorySnapshot;

public interface InventoryCommandOutboundPortV1 {
  InventorySnapshot restock(String productId, Long quantity);
  InventorySnapshot update(String productId, Long quantity);
  InventorySnapshot reserved(String productId, Long delta);
  InventorySnapshot consume(String productId, Long qty);
  InventorySnapshot release(String productId, Long qty);
}
