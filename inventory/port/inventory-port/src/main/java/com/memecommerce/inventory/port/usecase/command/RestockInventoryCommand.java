package com.memecommerce.inventory.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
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
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.qty = ValidationAssert.requirePositive("qty", qty);
    this.refundIdemKey = ValidationAssert.requireNonBlank("refundIdemKey", refundIdemKey);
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
