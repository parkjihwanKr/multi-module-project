package com.memecommerce.inventory.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class InventorySnapshot {
  private final String productId;
  private final Long availableQty;
  private final Long reservedQty;
  private final Long totalQty;

  @Builder
  private InventorySnapshot(String productId, Long availableQty, Long reservedQty, Long totalQty) {
    this.productId = productId;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
  }

  public static InventorySnapshot of(String productId, Long availableQty, Long reservedQty, Long totalQty) {
    return InventorySnapshot.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .build();
  }
}
