package com.memecommerce.inventory.port.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import java.time.Instant;

public interface InventoryAtomicRepositoryV1 {
  /** HOLD: availableQty -= qty, reservedQty += qty */
  Inventory reserve(ReserveInventoryCommand command, Instant now);
  /** CONFIRM/CONSUME: reservedQty -= qty */
  Inventory consume(String productId, Long qty, Instant now);
  /** RELEASE/EXPIRE: reservedQty -= qty, availableQty += qty */
  Inventory release(String productId, Long qty, Instant now);
  Inventory refundRestock(RestockInventoryCommand command, Instant now);
  Inventory put(Inventory inventory);            // 필요하면 전체 덮어쓰기(일반 put)
}
