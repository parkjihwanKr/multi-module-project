package com.memecommerce.inventory.infra.service;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.infra.repository.InventoryAtomicRepositoryImplV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryCommandServiceV1 {

  private final Clock clock;
  private final InventoryAtomicRepositoryImplV1 inventoryAtomicRepository;
  
  public Inventory restock(RestockInventoryCommand command) {
    // 1) 환불로 인한 재고 추가
    return inventoryAtomicRepository.refundRestock(command, now());
  }

  /**
   * HELD 생성: available -= qty, reserved += qty
   */
  public Inventory reserved(ReserveInventoryCommand command) {
    return inventoryAtomicRepository.reserve(command, now());
  }

  /**
   * 결제 확정: reserved -= qty
   */
  public Inventory consume(String productId, Long qty) {
    return inventoryAtomicRepository.consume(productId, qty, now());
  }

  /**
   * 취소/만료 해제: reserved -= qty, available += qty
   */
  public Inventory release(String productId, Long qty) {
    return inventoryAtomicRepository.release(productId, qty, now());
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
