package com.memecommerce.reservation.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmInventoryReservationCommand {

  private final String id;
  private final String orderId;
  private final Long productQty;
  private final String refundIdemKey;

  @Builder
  private ConfirmInventoryReservationCommand(
      String id, String orderId, Long productQty, String refundIdemKey){
    this.id = id;
    this.orderId = orderId;
    this.productQty = productQty;
    this.refundIdemKey = refundIdemKey;
  }

  public static ConfirmInventoryReservationCommand of(
      String id, String orderId, Long productQty, String refundIdemKey){
    return ConfirmInventoryReservationCommand.builder()
        .id(id)
        .orderId(orderId)
        .refundIdemKey(refundIdemKey)
        .productQty(productQty)
        .build();
  }
}
