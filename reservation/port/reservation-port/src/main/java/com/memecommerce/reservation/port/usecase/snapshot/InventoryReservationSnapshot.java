package com.memecommerce.reservation.port.usecase.snapshot;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class InventoryReservationSnapshot {

  private final String productId;
  private final Long reservedQty;
  private final Long ttl;
  private final String status;

  public static InventoryReservationSnapshot from(
      InventoryReservation inventoryReservation) {
    return InventoryReservationSnapshot.builder()
        .productId(inventoryReservation.getProductId())
        .reservedQty(inventoryReservation.getQuantity())
        .ttl(inventoryReservation.getTtl())
        .status(inventoryReservation.getStatus().getCode())
        .build();
  }
}
