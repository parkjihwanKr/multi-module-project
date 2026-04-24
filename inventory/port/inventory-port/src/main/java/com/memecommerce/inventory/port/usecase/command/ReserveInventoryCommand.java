package com.memecommerce.inventory.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReserveInventoryCommand {

  private final String productId;
  private final long qty;

  @Builder
  private ReserveInventoryCommand(String productId, long qty){
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.qty = ValidationAssert.requirePositive("qty", qty);
  }

  public static ReserveInventoryCommand of(String productId, long qty){
    return ReserveInventoryCommand.builder()
        .productId(productId)
        .qty(qty)
        .build();
  }
}
