package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryCommandOutboundPortImplV1 implements InventoryCommandOutboundPortV1 {

  private final Clock clock;
  private final InventoryAtomicRepositoryV1 inventoryAtomicRepository;

  @Override
  public InventorySnapshot restock(RestockInventoryCommand command) {
    // 1) 환불로 인한 재고 추가
    Inventory inventory =
        inventoryAtomicRepository.refundRestock(command, now());

    // 2) 재고 추가 스냅샷 응답 반환
    return InventorySnapshot.from(inventory);
  }

  /**
   * HELD 생성: available -= qty, reserved += qty
   */
  @Override
  public InventorySnapshot reserved(ReserveInventoryCommand command) {
    Inventory updated = inventoryAtomicRepository.reserve(command, now());
    return InventorySnapshot.from(updated);
  }

  /**
   * 결제 확정: reserved -= qty
   */
  @Override
  public InventorySnapshot consume(String productId, Long qty) {
    Inventory updated = inventoryAtomicRepository.consume(productId, qty, now());
    return InventorySnapshot.from(updated);
  }

  /**
   * 취소/만료 해제: reserved -= qty, available += qty
   */
  @Override
  public InventorySnapshot release(String productId, Long qty) {
    Inventory updated = inventoryAtomicRepository.release(productId, qty, now());
    return InventorySnapshot.from(updated);
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
