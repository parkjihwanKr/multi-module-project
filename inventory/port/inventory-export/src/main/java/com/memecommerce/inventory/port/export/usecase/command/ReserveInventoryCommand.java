package com.memecommerce.inventory.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ReserveInventoryCommand {
  private final String productId;
  private final long quantity;
  private final long expectedVer;

  @Builder
  public ReserveInventoryCommand(String productId, long quantity, long expectedVer) {
    this.productId = productId;
    this.quantity = quantity;
    this.expectedVer = expectedVer;
  }

  public static ReserveInventoryCommand of(String productId, long quantity, long expectedVer) {
    return ReserveInventoryCommand.builder()
        .productId(productId)
        .quantity(quantity)
        .expectedVer(expectedVer)
        .build();
  }
}
