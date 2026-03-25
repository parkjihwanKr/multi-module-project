package com.memecommerce.inventory.port.repository;

import com.memecommerce.inventory.domain.entity.Inventory;

public interface InventoryAtomicRepositoryV1 {

  /** 관리자 보정: availableQty += qty */
  Inventory increaseAvail(String productId, Long qty);

  /** 관리자 보정: availableQty -= qty */
  Inventory decreaseAvail(String productId, Long qty);

  /** HOLD: availableQty -= qty, reservedQty += qty */
  Inventory reserve(String productId, Long qty);

  /** CONFIRM/CONSUME: reservedQty -= qty */
  Inventory consume(String productId, Long qty);

  /** RELEASE/EXPIRE: reservedQty -= qty, availableQty += qty */
  Inventory release(String productId, Long qty);
  Inventory restock(Inventory inventory);         // attribute_not_exists 기반 “최초 생성”
  Inventory put(Inventory inventory);            // 필요하면 전체 덮어쓰기(일반 put)
}
