package com.memecommerce.inventory.port.consumer.event.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ReserveInventoryCommand {

  private final String productId;
  private final long qty;

  @Builder
  private ReserveInventoryCommand(String productId, long qty){
    this.productId = productId;
    this.qty = qty;
  }

  public static ReserveInventoryCommand of(String productId, long qty){
    return ReserveInventoryCommand.builder()
        .productId(productId)
        .qty(qty)
        .build();
  }
}
