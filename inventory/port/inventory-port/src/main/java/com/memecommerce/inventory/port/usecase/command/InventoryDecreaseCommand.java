package com.memecommerce.inventory.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class InventoryDecreaseCommand {
  private final String productId;
  private final Long reservedQty;

  public InventoryDecreaseCommand (String productId, Long reservedQty){
    DomainAssert.requireNonNull("productId", productId);
    if (reservedQty > 0)
      throw new InventoryCustomException(InventoryExceptionCode.QUANTITY_IS_POSITIVE);
    this.productId = productId;
    this.reservedQty = reservedQty;
  }

  public static InventoryDecreaseCommand of(String productId, Long reservedQty){
    return InventoryDecreaseCommand.builder()
        .productId(productId)
        .reservedQty(reservedQty)
        .build();
  }
}
