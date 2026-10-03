package com.memecommerce.order.port.fulfillment.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ShipProductOrderCommand {

  private final String orderId;
  private final String sellerSub;
  private final String idempotencyKey;

  @Builder
  private ShipProductOrderCommand(String orderId, String sellerSub, String idempotencyKey) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.sellerSub = ValidationAssert.requireNonBlank("sellerSub", sellerSub);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
  }

  public static ShipProductOrderCommand of(
      String orderId, String sellerSub, String idempotencyKey) {
    return ShipProductOrderCommand.builder()
        .orderId(orderId)
        .sellerSub(sellerSub)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
