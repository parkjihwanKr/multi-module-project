package com.memecommerce.inventory.port.usecase.snapshot;

import com.memecommerce.inventory.domain.entity.Inventory;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class InventorySnapshot {
  private final String productId;
  private final Long availableQty;
  private final Long reservedQty;
  private final Long totalQty;

  public static InventorySnapshot from(Inventory inventory){
    return InventorySnapshot.builder()
        .productId(inventory.getProductId())
        .availableQty(inventory.getAvailableQty())
        .reservedQty(inventory.getReservedQty())
        .totalQty(inventory.getTotalQty())
        .build();
  }
}
