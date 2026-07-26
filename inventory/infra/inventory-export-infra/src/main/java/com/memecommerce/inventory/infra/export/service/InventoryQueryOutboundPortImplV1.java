package com.memecommerce.inventory.infra.export.service;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.export.repository.InventoryQueryOutboundAdapterV1;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryQueryOutboundPortImplV1 implements InventoryQueryOutboundPortV1 {
  private final InventoryQueryOutboundAdapterV1 inventoryQueryRepository;

  @Override
  public InventorySnapshot getById(String productId) {
    Inventory inventory = inventoryQueryRepository.findById(productId)
        .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));
    return InventorySnapshot.of(
        inventory.getProductId(),
        inventory.getAvailableQty(),
        inventory.getReservedQty(),
        inventory.getTotalQty(),
        inventory.getVer());
  }
}
