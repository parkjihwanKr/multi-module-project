package com.memecommerce.inventory.port.consumer.event.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RestockInventoryCommand {

  private final String productId;
  private final long qty;
  private final String refundIdemKey;
  @Builder
  private RestockInventoryCommand(
      String productId, long qty, String refundIdemKey){
    this.productId = productId;
    this.qty = qty;
    this.refundIdemKey = refundIdemKey;
  }

  public static RestockInventoryCommand of(
      String productId, long qty, String refundIdemKey){
    return RestockInventoryCommand.builder()
        .productId(productId)
        .qty(qty)
        .refundIdemKey(refundIdemKey)
        .build();
  }
}
