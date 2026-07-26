package com.memecommerce.inventory.infra.export.validator;

import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.export.usecase.command.ReleaseInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;
import java.time.Instant;

public class InventoryOutboundValidator {
  public void validProductId(String productId) {
    if (productId == null || productId.isBlank()) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "productId");
    }
  }

  public void validateReserve(ReserveInventoryCommand command, Instant now){
    if (command == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "command");
    }
    validProductId(command.getProductId());
    validPositiveQty(command.getQuantity());
    validExpectedVer(command.getExpectedVer());
    validNow(now);
  }

  public void validateRelease(ReleaseInventoryCommand command, Instant now){
    if (command == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "command");
    }
    validProductId(command.getProductId());
    validPositiveQty(command.getQuantity());
    validExpectedVer(command.getExpectedVer());
    validNow(now);
  }

  private void validPositiveQty(long quantity) {
    if (quantity <= 0L) {
      throw new InventoryCustomException(InventoryExceptionCode.QUANTITY_IS_POSITIVE);
    }
  }

  private void validExpectedVer(long expectedVer) {
    if (expectedVer < 0L) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "expectedVer");
    }
  }

  private void validNow(Instant now) {
    if (now == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "now");
    }
  }
}
