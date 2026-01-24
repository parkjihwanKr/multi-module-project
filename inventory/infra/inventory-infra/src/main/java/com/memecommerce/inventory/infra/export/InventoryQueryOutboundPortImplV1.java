package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryQueryOutboundPortImplV1 implements InventoryQueryOutboundPortV1 {
  private final InventoryFactory inventoryFactory;
  private final InventoryCrudRepositoryV1 inventoryCrudRepository;

  @Override
  public InventorySnapshot create(String productId, Long quantity) {
    Inventory inventory = inventoryFactory.from(productId, quantity);
    inventoryCrudRepository.create(inventory);
    return InventorySnapshot.from(inventory);
  }

  @Override
  public InventorySnapshot findByProductId(String productId) {
    Inventory inventory = inventoryCrudRepository.findById(productId)
        .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));
    return InventorySnapshot.from(inventory);
  }
}
