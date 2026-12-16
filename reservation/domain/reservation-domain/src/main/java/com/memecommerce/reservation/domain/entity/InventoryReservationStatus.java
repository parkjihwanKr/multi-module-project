package com.memecommerce.reservation.domain.entity;

import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import java.util.Set;

public enum InventoryReservationStatus {
  HELD("HELD"),
  CONSUMED("CONSUMED"),
  RELEASED("RELEASED"),
  REFUNDED("REFUNDED"),
  EXPIRED("EXPIRED");

  private final String code;

  InventoryReservationStatus(String code) {
    this.code = code;
  }

  public String getCode() { return code; }

  public static InventoryReservationStatus from(String s) {
    if (s == null) return null;
    for (InventoryReservationStatus v : values())
      if (v.code.equalsIgnoreCase(s)) return v;
    throw new InventoryReservationCustomException(
        InventoryReservationExceptionCode.NOT_EXIST_STATUS);
  }

  public static InventoryReservationStatus fromCode(String s){
    Set<InventoryReservationStatus> inventoryReservationStatusSet
        = Set.of(HELD, CONSUMED, RELEASED, REFUNDED, EXPIRED);
    for (InventoryReservationStatus status : inventoryReservationStatusSet)
      if(status.getCode().equals(s))
        return status;

    throw new InventoryReservationCustomException(
        InventoryReservationExceptionCode.NOT_EXIST_STATUS);
  }

}
