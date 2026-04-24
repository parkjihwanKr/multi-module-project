package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryQueryRepositoryV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryQueryOutboundPortImplV1 implements InventoryQueryOutboundPortV1 {
  private final InventoryQueryRepositoryV1 inventoryQueryRepository;

  @Override
  public InventorySnapshot getById(String productId) {
    return inventoryQueryRepository.findById(productId)
        .map(InventorySnapshot::from)
        .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));
  }
}
