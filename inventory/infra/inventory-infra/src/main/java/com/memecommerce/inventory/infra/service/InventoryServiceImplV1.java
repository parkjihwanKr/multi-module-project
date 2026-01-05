package com.memecommerce.inventory.infra.service;

import com.memecommerce.inventory.port.repository.InventoryRepositoryV1;
import com.memecommerce.inventory.port.service.InventoryServiceV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryServiceImplV1 implements InventoryServiceV1 {

  private final InventoryRepositoryV1 inventoryRepository;

  @Override
  public InventorySnapshot increaseStock(String productId, long quantity){
    inventoryRepository.increase(productId, quantity);
    return null;
  }

  @Override
  public InventorySnapshot decreaseStock(String productId, long stock) {
    inventoryRepository.decrease(productId, stock);
    return null;
  }
}
