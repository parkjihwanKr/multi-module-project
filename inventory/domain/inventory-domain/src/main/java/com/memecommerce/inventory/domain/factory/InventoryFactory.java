package com.memecommerce.inventory.domain.factory;

import com.memecommerce.inventory.domain.entity.Inventory;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class InventoryFactory {
  private final Clock clock;
  public InventoryFactory(Clock clock){
    this.clock = Objects.requireNonNull(clock);
  }

  // 최초의 상품 생성 시, Inventory 생성이기에, avail = total
  public Inventory from(String productId, Long totalQty){
    Instant now = Instant.now(clock);
    return Inventory.Builder.builder()
        .productId(productId)
        .availableQty(totalQty)
        .reservedQty(0L)
        .totalQty(totalQty)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
