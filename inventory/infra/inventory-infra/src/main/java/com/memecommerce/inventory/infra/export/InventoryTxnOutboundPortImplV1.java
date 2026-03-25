package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.export.InventoryTxnOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryTxnRepositoryV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryTxnOutboundPortImplV1 implements InventoryTxnOutboundPortV1 {

  private final InventoryTxnRepositoryV1 inventoryTxnRepository;

  @Override
  public InventorySnapshot applyReservedDelta(String productId, long delta) {
    if (delta == 0L) {
      throw new InventoryCustomException(
          InventoryExceptionCode.BAD_REQUEST_COMMAND_PORT);
    }

    Inventory updated = (delta > 0)
        ? inventoryTxnRepository.decrease(productId, delta)   // 더 예약 => avail 감소
        : inventoryTxnRepository.increase(productId, -delta); // 예약 감소 => avail 증가

    return InventorySnapshot.from(updated);
  }
}
