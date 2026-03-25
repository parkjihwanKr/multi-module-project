package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryQueryRepositoryV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

@Deprecated
@RequiredArgsConstructor
public class InventoryQueryOutboundPortImplV1 implements InventoryQueryOutboundPortV1 {
  private final InventoryFactory inventoryFactory;
  private final InventoryQueryRepositoryV1 inventoryQueryRepository;
}
