package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;

enum DecreaseMode {
  PREPARE,
  REUSE,
  OVERWRITE;

  static DecreaseMode from(String raw) {
    if (raw == null || raw.isBlank())
      throw new InventoryCustomException(InventoryExceptionCode.UNSUPPORTED_MODE);

    try {
      return DecreaseMode.valueOf(raw.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      throw new InventoryCustomException(InventoryExceptionCode.UNSUPPORTED_MODE);
    }
  }
}