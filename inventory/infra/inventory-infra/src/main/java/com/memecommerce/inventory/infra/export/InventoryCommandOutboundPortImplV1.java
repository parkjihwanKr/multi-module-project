package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryQueryRepositoryV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import lombok.RequiredArgsConstructor;

// write-only
@RequiredArgsConstructor
public class InventoryCommandOutboundPortImplV1 implements InventoryCommandOutboundPortV1 {
  private final InventoryFactory inventoryFactory;
  private final InventoryQueryRepositoryV1 inventoryQueryRepository;
  private final InventoryAtomicRepositoryV1 inventoryAtomicRepository;

  @Override
  public InventorySnapshot restock(String productId, Long quantity) {
    Inventory inventory = inventoryFactory.from(productId, quantity);
    inventoryAtomicRepository.restock(inventory);
    return InventorySnapshot.from(inventory);
  }

  /**
   * 관리자 수량 보정(available을 목표값으로 맞춤)
   * - 주의: 이 유스케이스는 Reservation(hold/consume/release) 의미와 다르므로
   *   consume/release를 쓰면 안 됨.
   */
  @Override
  public InventorySnapshot update(String productId, Long requestAvailQty) {
    Inventory inventory = findById(productId);

    long delta = calcDelta(inventory.getAvailableQty(), requestAvailQty); // request - current
    if (delta == 0L) return InventorySnapshot.from(inventory);

    // delta > 0 이면 available 증가, delta < 0 이면 available 감소
    Inventory updated =
        (delta > 0L)
            ? inventoryAtomicRepository.increaseAvail(productId, delta)
            : inventoryAtomicRepository.decreaseAvail(productId, -delta);

    return InventorySnapshot.from(updated);
  }

  /**
   * HELD 생성: available -= qty, reserved += qty
   */
  @Override
  public InventorySnapshot reserved(String productId, Long qty) {
    Inventory updated = inventoryAtomicRepository.reserve(productId, qty);
    return InventorySnapshot.from(updated);
  }

  /**
   * 결제 확정: reserved -= qty
   */
  @Override
  public InventorySnapshot consume(String productId, Long qty) {
    Inventory updated = inventoryAtomicRepository.consume(productId, qty);
    return InventorySnapshot.from(updated);
  }

  /**
   * 취소/만료 해제: reserved -= qty, available += qty
   */
  @Override
  public InventorySnapshot release(String productId, Long qty) {
    Inventory updated = inventoryAtomicRepository.release(productId, qty);
    return InventorySnapshot.from(updated);
  }

  private long calcDelta(Long currentAvailQty, Long requestAvailQty) {
    if (requestAvailQty == null)
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "quantity");
    if (currentAvailQty == null)
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    return requestAvailQty - currentAvailQty;
  }

  private Inventory findById(String productId) {
    return inventoryQueryRepository.findById(productId)
        .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));
  }
}
