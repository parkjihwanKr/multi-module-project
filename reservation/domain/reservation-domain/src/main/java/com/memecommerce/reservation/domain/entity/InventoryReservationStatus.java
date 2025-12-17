package com.memecommerce.reservation.domain.entity;

public enum InventoryReservationStatus {
  HELD("HELD"),
  CONFIRMED("CONFIRMED"),
  RELEASED("RELEASED");

  private final String code;

  InventoryReservationStatus(String code) {
    this.code = code;
  }

  public String getCode() { return code; }

  public static InventoryReservationStatus from(String s) {
    if (s == null) return null;
    for (InventoryReservationStatus v : values()) {
      if (v.code.equalsIgnoreCase(s)) return v;
    }
    throw new IllegalArgumentException("Unknown ReservationStatus: " + s);
  }
}
