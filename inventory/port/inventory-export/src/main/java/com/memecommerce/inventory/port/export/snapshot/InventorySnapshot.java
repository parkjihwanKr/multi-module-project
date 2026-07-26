package com.memecommerce.inventory.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class InventorySnapshot {
  private final String productId;
  private final Long availableQty;
  private final Long reservedQty;
  private final Long totalQty;
  private final Long ver;

  @Builder
  private InventorySnapshot(
      String productId, Long availableQty, Long reservedQty, Long totalQty, Long ver) {
    this.productId = productId;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
    this.ver = ver;
  }

  public static InventorySnapshot of(String productId, Long availableQty, Long reservedQty, Long totalQty) {
    return of(productId, availableQty, reservedQty, totalQty, null);
  }

  public static InventorySnapshot of(
      String productId, Long availableQty, Long reservedQty, Long totalQty, Long ver) {
    return InventorySnapshot.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .ver(ver)
        .build();
  }
}
