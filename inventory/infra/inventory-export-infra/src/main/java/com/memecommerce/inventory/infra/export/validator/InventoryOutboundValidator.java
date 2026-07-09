package com.memecommerce.inventory.infra.export.validator;

import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;

public class InventoryOutboundValidator {
  public void validProductId(String productId) {
    if (productId == null || productId.isBlank()) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "productId");
    }
  }
}
